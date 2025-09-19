package io.github.lmiz2.uuidv47;

import io.github.lmiz2.uuidv47.UuidV47;
import org.openjdk.jmh.annotations.*;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
public class UuidV47Benchmark {
    private static final UuidV47.Key KEY =
            new UuidV47.Key(0x0123456789ABCDEFL, 0x0FEDCBA987654321L);
    private UUID v7 = UUID.fromString("018ef1a0-0000-7000-8000-000000000001");

    @Benchmark
    public UUID encode() {
        return UuidV47.encode(v7, KEY);
    }

    @Benchmark
    public UUID roundtrip() {
        return UuidV47.decode(UuidV47.encode(v7, KEY), KEY);
    }
}
