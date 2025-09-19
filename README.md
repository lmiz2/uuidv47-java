# uuidv47 Java implementation

Independent Java implementation of [UUIDv47](https://github.com/stateless-me/uuidv47) — store native UUIDv7 in your
database for ordering and locality, while exposing a UUIDv4-looking façade at system boundaries (APIs, logs, public
IDs). This is a pure Java implementation with minimal dependencies.

Core idea: XOR-mask only the v7 48-bit timestamp using a SipHash-2-4 stream keyed with a 128-bit secret, so data stays
v7 internally but looks like v4 externally.<br/>

---

# Features

- ☑️ Pure Java, minimal deps (just a SipHash library)
- ☑️ Honors RFC 9562 UUIDv7 layout
- ☑️ Bidirectional: encode(v7 → v4 façade) and decode(v4 façade → v7)
- ☑️ Aims for byte-for-byte compatibility with reference algorithms given the same inputs/key
- ☑️ JMH benchmarks included

---

# Requirements

- JDK 17+

---

# Installation

## From Maven Central

### Gradle

```groovy
dependencies {
    implementation "io.github.lmiz2.uuidv47:core:0.1.0"
}
```

### Maven

```xml

<dependency>
    <groupId>io.github.lmiz2.uuidv47</groupId> // io.github.lmiz2 ? 
    <artifactId>core</artifactId>
    <version>0.1.0</version>
</dependency>
```

---

# Quick Start

```java
import io.github.lmiz2.uuidv47.UuidV47;

import java.util.UUID;

class JavaExample {
    public static void main(String[] args) {

        UuidV47.Key key = new UuidV47.Key(0x0123456789ABCDEFL, 0x0FEDCBA987654321L);

        // 1) v7 → v4 façade
        UUID v7 = UUID.fromString("018ef1a0-0000-7000-8000-000000000001");
        UUID facade = UuidV47.encode(v7, key);
        assert facade.version() == 4;

        // 2) v4 façade → v7
        UUID back = UuidV47.decode(facade, key);
        assert back.equals(v7);
        assert back.version() == 7;
    }
}

```

Security note: key(k0,k1) is a 128-bit secret. Generate it with a secure RNG and never hard-code it in source or images.

---

# API

```java
public final class UuidV47 {
    public static final class Key {
        private final byte[] bytes;

        public Key(byte[] inBytes);

        public Key(Long high, Long low);
    }

    /** v7 -> v4 façade */
    public static UUID encode(UUID v7, Key key);

    /** v4 façade -> v7 */
    public static UUID decode(UUID facade, Key key);
}

```

- encode: input must be UUIDv7; output is UUIDv4 (version=4 with RFC variant).
- decode: input must be a UUIDv4 façade; output is the original UUIDv7.
- Internally only the 48-bit timestamp is XOR-masked; random bits and variant remain intact.

---

# How It Works

1. Build a 10-byte message from the v7 random field.
2. Compute SipHash-2-4 with your 128-bit key → 64-bit result.
3. Take the upper 48 bits as the mask and XOR with the v7 timestamp (48b).
4. encode: set version to 4; decode: restore with XOR and set version back to 7 (variant stays RFC 4122 10xxxxxx).

Fixing this rule ensures different language implementations can yield identical bytes for the same inputs/key.

---

# Benchmark

Benchmarks live in the bench module.

## Run all benchmarks

```shell
./gradlew :bench:jmh
```

## Result on MacBook Pro M4

```
Benchmark                    Mode  Cnt   Score   Error   Units
UuidV47Benchmark.encode     thrpt   25  62.342 ± 0.337  ops/us
UuidV47Benchmark.roundtrip  thrpt   25  30.341 ± 0.248  ops/us
```

---

# Testing

```shell
./gradlew clean build
```

- Round-trip: for random v7 values, check decode(encode(v7)) == v7.

Add cross-tests against reference vectors (input v7, key, expected façade) to guarantee byte-level compatibility.

---

# Key Management

- Generate: produce a 128-bit key (k0,k1) with a secure RNG.
- Store: use environment secrets, a vault/KMS, etc. — never embed in source or images.
- Rotate: keep a key ID so you can pick the right key for decoding. Old façades can be decoded with the old key and
  re-encoded with the new key.

---

# Why “v47”?

- Ordering & locality: keep native v7 in the DB → efficient time-ordered indexes.
- Minimize information leakage: present v4 externally to hide creation-time patterns.
- Interoperability: both sides are ordinary UUIDs, so plumbing stays simple.

---

# Versioning

- Uses SemVer. During 0.y.z, APIs may change.

---

# Contributing

Issues and PRs are welcome.
When changing core logic, please include test vectors (input v7, key, expected façade).
---

# FAQ

## Who generates v7?

This library focuses on encode/decode. Use a JVM v7 generator or a trusted source in your system.

## Is it interoperable with other languages?

Given the same inputs/key and the same masking rule, it aims to be byte-identical. Cross-tests are recommended.

## What if I lose the key?

You cannot recover the original v7 from façades. Treat the key like any other critical secret with proper
backup/rotation.

---

License & Credits

[MIT, Copyright (c) 2025 lmiz2 Limited](LICENSE)
