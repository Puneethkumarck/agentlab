// Prints the steps that Fsrs7Test compares the Java port with. See README.md.
use fsrs::{MemoryState, FSRS};

const QUESTIONS: usize = 24;
const REVIEWS: usize = 12;
// Days between two reviews: from seconds to years, early, on time and late.
const DAYS: [f32; 13] = [
    0.0, 0.0005, 0.007, 0.05, 0.4, 1.0, 1.7, 3.0, 8.0, 21.0, 60.0, 200.0, 900.0,
];

fn main() {
    let fsrs = FSRS::default();
    // A fixed linear congruential generator, so that every run prints the same steps.
    let mut seed: u64 = 274;
    let mut pick = |below: usize| {
        seed = (seed * 1_103_515_245 + 12_345) % (1 << 31);
        (seed >> 8) as usize % below
    };
    println!("question,review,days,rating,stability,fast_stability,difficulty,interval");
    for question in 1..=QUESTIONS {
        let mut state: Option<MemoryState> = None;
        for review in 1..=REVIEWS {
            let days = if review == 1 { 0.0 } else { DAYS[pick(DAYS.len())] };
            // The first questions start with each rating; good is the most common one, as in life.
            let rating = if review == 1 { (question - 1) % 3 + 1 } else { [1, 2, 3, 3, 3][pick(5)] };
            let next = fsrs.next_states_with_elapsed_days(state, 0.9, days).unwrap();
            let step = match rating {
                1 => next.again,
                2 => next.hard,
                _ => next.good,
            };
            println!(
                "{question},{review},{days},{rating},{},{},{},{}",
                step.memory.stability,
                step.memory.stability_fast,
                step.memory.difficulty,
                step.interval
            );
            state = Some(step.memory);
        }
    }
}
