# Reference values for FSRS-7

`Fsrs7` in the study coach is a port of [`fsrs-rs`](https://github.com/open-spaced-repetition/fsrs-rs) 7.0.0. This program prints the 288 steps that `Fsrs7Test` compares it with: 24 questions with 12 reviews each, from seconds to years apart. Every run prints the same.

```sh
cd agents/coach/reference/fsrs
cargo run --release > ../../src/testFixtures/resources/fsrs7-reference.csv
```

It needs Rust 1.95 or later. With an older one, from 1.90, put this before `cargo`: `RUSTC_BOOTSTRAP=1 RUSTFLAGS="-Zcrate-attr=feature(cfg_select)"`. The build of the agent does not run it.

To move to a newer `fsrs-rs`, change the version in `Cargo.toml`, print the steps again, and port what changed until the test passes. The license of `fsrs-rs` is in `src/main/resources/META-INF/licenses/fsrs-rs.txt` and goes into the agent's jar.
