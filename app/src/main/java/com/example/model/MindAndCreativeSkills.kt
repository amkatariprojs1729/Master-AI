package com.example.model

internal object MindAndCreativeSkills {

    val mindAndStrategySkills: List<SkillTemplate> = listOf(
        SkillTemplate(
            id = "chess",
            name = "Chess",
            category = SkillCategory.MIND_STRATEGY,
            tagline = "Tactical calculation, opening principles, positional plans, and clean endgames.",
            defaultGoal = "Play confident blunder-free games with sharp tactical vision and endgame technique",
            searchAliases = listOf("tactics", "endgame", "opening", "elo"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Board Vision",
                    title = "Piece Safety & Blunder Check Routine",
                    summary = "Build automatic threat scanning before every move so free pieces are never left hanging.",
                    objectives = listOf(
                        "Check opponent checks, captures, and threats before touching a piece",
                        "Execute clean checkmates with queen+rook and king+queen"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Board Vision",
                    title = "Classical Opening Principles",
                    summary = "Control the center, develop knights before bishops, and castle early without memorizing 20 moves.",
                    objectives = listOf(
                        "Occupy or pressure e4/d4/e5/d5 with pawns and minor pieces",
                        "Connect rooks cleanly within the first 10 moves"
                    ),
                    prerequisiteTitles = listOf("Piece Safety & Blunder Check Routine"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Board Vision",
                    title = "Core Tactical Motifs",
                    summary = "Spot forks, pins, skewers, and discovered attacks instantaneously in live games.",
                    objectives = listOf(
                        "Solve mixed motif puzzles accurately without guessing",
                        "Recognize loose pieces that invite double attacks"
                    ),
                    prerequisiteTitles = listOf("Classical Opening Principles"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Strategy",
                    title = "Pawn Structure & Weak Squares",
                    summary = "Use pawn breaks, outposts, and open files to create long-term positional pressure.",
                    objectives = listOf(
                        "Identify backward pawns, isolated pawns, and knight outposts",
                        "Plan timely pawn breaks to open lines for rooks"
                    ),
                    prerequisiteTitles = listOf("Core Tactical Motifs"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Strategy",
                    title = "Essential King & Pawn Endgames",
                    summary = "Convert small advantages using opposition, key squares, and passed pawn races.",
                    objectives = listOf(
                        "Apply direct and distant opposition correctly",
                        "Evaluate Lucena and Philidor rook endgame positions"
                    ),
                    prerequisiteTitles = listOf("Pawn Structure & Weak Squares"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Strategy",
                    title = "Candidate Moves & 3-Ply Calculation",
                    summary = "Compare 2-3 candidate plans systematically instead of playing the first tempting move.",
                    objectives = listOf(
                        "Visualize forcing lines three ply deep cleanly",
                        "Annotate your own rapid games to diagnose recurring errors"
                    ),
                    prerequisiteTitles = listOf("Essential King & Pawn Endgames"),
                    estimatedMinutes = 40
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Mastery",
                    title = "Prophylaxis & Dynamic Imbalances",
                    summary = "Anticipate opponent counterplay early and balance material against initiative or bishop pair.",
                    objectives = listOf(
                        "Ask 'What is my opponent threatening next?' on every critical turn",
                        "Evaluate positional exchange sacrifices accurately"
                    ),
                    prerequisiteTitles = listOf("Candidate Moves & 3-Ply Calculation"),
                    estimatedMinutes = 45
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Mastery",
                    title = "Deep Opening Repertoire & Model Games",
                    summary = "Study grandmaster model games in your chosen structures to absorb middlegame plans.",
                    objectives = listOf(
                        "Build a cohesive white and black repertoire against main replies",
                        "Recall typical piece maneuvers in your signature pawn structures"
                    ),
                    prerequisiteTitles = listOf("Prophylaxis & Dynamic Imbalances"),
                    estimatedMinutes = 45
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "chess_tactics_sprint",
                    title = "Tactical Pattern Sprint",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Solve 10 untimed puzzles focusing on checks, captures, and threats first",
                        "Say the full 2-3 move forcing line out loud before making a move",
                        "Review every missed puzzle to name the tactical motif (pin, fork, deflection)"
                    ),
                    targetOutcome = "Sharper tactical vision and fewer one-move blunders"
                ),
                PracticeRoutineTemplate(
                    id = "chess_rapid_postmortem",
                    title = "Rapid Game + Postmortem Review",
                    cadence = "4x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Play one 15+10 rapid game with full blunder-check discipline",
                        "Write down 3 critical turning points without an engine first",
                        "Verify your calculation against analysis and save the main lesson"
                    ),
                    targetOutcome = "Disciplined candidate-move thinking under clock pressure"
                ),
                PracticeRoutineTemplate(
                    id = "chess_endgame_drills",
                    title = "Practical Endgame & Prophylaxis Drill",
                    cadence = "3x/week • 25 min",
                    focusStage = "Advanced",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "Play out 3 theoretical rook or minor-piece endgames from memory",
                        "Analyze 1 master game concentrating solely on prophylactic moves",
                        "Log one structural plan to test in your next session"
                    ),
                    targetOutcome = "High endgame conversion rate and calm defensive accuracy"
                )
            )
        ),

        SkillTemplate(
            id = "psychology",
            name = "Psychology",
            category = SkillCategory.MIND_STRATEGY,
            tagline = "Cognitive biases, emotional regulation, habit loops, and human motivation.",
            defaultGoal = "Understand cognitive science and apply evidence-based psychology to decisions and relationships",
            searchAliases = listOf("cognition", "habits", "behavior", "cognitive bias"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Mindsets",
                    title = "Dual-Process Thinking & Cognitive Biases",
                    summary = "Distinguish fast heuristic judgments from deliberate analytical reasoning in everyday choices.",
                    objectives = listOf(
                        "Spot confirmation bias, anchoring, and availability bias in real life",
                        "Pause fast emotional reactions with structured reflection prompts"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Mindsets",
                    title = "Attention, Working Memory & Cognitive Load",
                    summary = "Protect mental bandwidth by understanding how attention bottlenecks shape learning and stress.",
                    objectives = listOf(
                        "Explain why task-switching degrades comprehension and accuracy",
                        "Design low-distraction focus blocks tailored to memory limits"
                    ),
                    prerequisiteTitles = listOf("Dual-Process Thinking & Cognitive Biases"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Mindsets",
                    title = "Habit Loops & Behavioral Conditioning",
                    summary = "Deconstruct cue-craving-response-reward cycles to reshape daily behaviors reliably.",
                    objectives = listOf(
                        "Audit existing triggers using implementation intentions",
                        "Lower friction for positive habits and add friction for unhelpful loops"
                    ),
                    prerequisiteTitles = listOf("Attention, Working Memory & Cognitive Load"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Applied Behavior",
                    title = "Emotion Regulation & Cognitive Reframing",
                    summary = "Apply CBT-inspired thought records to separate observable facts from catastrophic interpretations.",
                    objectives = listOf(
                        "Practice naming affective states with high emotional granularity",
                        "Construct balanced alternative appraisals during stress"
                    ),
                    prerequisiteTitles = listOf("Habit Loops & Behavioral Conditioning"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Applied Behavior",
                    title = "Motivation, Self-Determination & Grit",
                    summary = "Build intrinsic momentum through autonomy, competence feedback, and purposeful relatedness.",
                    objectives = listOf(
                        "Replace brittle willpower with structured environment design",
                        "Calibrate challenge level to sustain flow states"
                    ),
                    prerequisiteTitles = listOf("Emotion Regulation & Cognitive Reframing"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Applied Behavior",
                    title = "Social Perception & Empathy Accuracy",
                    summary = "Recognize fundamental attribution error, active listening cues, and psychological safety.",
                    objectives = listOf(
                        "Run reflective paraphrasing without jumping to advice",
                        "Identify groupthink and social conformity pressures"
                    ),
                    prerequisiteTitles = listOf("Motivation, Self-Determination & Grit"),
                    estimatedMinutes = 30
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Synthesis",
                    title = "Decision Science Under Uncertainty",
                    summary = "Apply base-rate reasoning, pre-mortems, and calibration journals to high-stakes choices.",
                    objectives = listOf(
                        "Run a 10-minute pre-mortem before major commitments",
                        "Track confidence calibration across real predictions"
                    ),
                    prerequisiteTitles = listOf("Social Perception & Empathy Accuracy"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Synthesis",
                    title = "Evaluating Psychological Studies Critically",
                    summary = "Read research claims skeptically by checking sample size, effect size, controls, and replication.",
                    objectives = listOf(
                        "Distinguish correlation, confounding, and causal experimental design",
                        "Audit pop-psychology claims against primary evidence"
                    ),
                    prerequisiteTitles = listOf("Decision Science Under Uncertainty"),
                    estimatedMinutes = 40
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "psych_bias_audit",
                    title = "Daily Cognitive Bias & Reframing Log",
                    cadence = "Daily • 10 min",
                    focusStage = "Beginner",
                    durationMinutes = 10,
                    drillSteps = listOf(
                        "Record one strong reaction or assumption from today",
                        "Identify one likely cognitive bias (e.g., anchoring or attribution error)",
                        "Write one objective alternative interpretation grounded in evidence"
                    ),
                    targetOutcome = "Greater metacognitive awareness and calmer judgment"
                ),
                PracticeRoutineTemplate(
                    id = "psych_empathy_drill",
                    title = "Active Listening & Perspective Check",
                    cadence = "3x/week • 15 min",
                    focusStage = "Intermediate",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "In one conversation, summarize the other person's core concern before replying",
                        "Notice any urge to interrupt or defend and label the feeling internally",
                        "Journal one insight about unspoken motivations or needs"
                    ),
                    targetOutcome = "Stronger interpersonal trust and empathy accuracy"
                ),
                PracticeRoutineTemplate(
                    id = "psych_calibration_review",
                    title = "Prediction & Pre-Mortem Calibration",
                    cadence = "Weekly • 20 min",
                    focusStage = "Advanced",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Write 2 concrete predictions with explicit percentage confidence",
                        "Review past predictions from 2-4 weeks ago for over/under-confidence",
                        "Run a brief pre-mortem on next week's highest-stakes priority"
                    ),
                    targetOutcome = "Sharp real-world decision hygiene under uncertainty"
                )
            )
        ),

        SkillTemplate(
            id = "gaming",
            name = "Gaming",
            category = SkillCategory.MIND_STRATEGY,
            tagline = "Mechanical precision, resource tempo, map awareness, and VOD self-review.",
            defaultGoal = "Climb competitively through deliberate mechanical drills, macro awareness, and tilt-free review",
            searchAliases = listOf("esports", "aim", "strategy games", "vod review"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Mechanics",
                    title = "Ergonomics, Controls & Input Consistency",
                    summary = "Lock in stable sensitivity, keybinds, and visual clarity so muscle memory compounds.",
                    objectives = listOf(
                        "Configure optimal FOV, keybinds, and sensitivity settings",
                        "Build a 10-minute warm-up sequence before ranked play"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Mechanics",
                    title = "Spatial Positioning & Risk Management",
                    summary = "Use cover, spacing, and retreat routes to eliminate avoidable early mistakes.",
                    objectives = listOf(
                        "Maintain natural cover or safe spacing during engagements",
                        "Recognize lost fights early and reset resources cleanly"
                    ),
                    prerequisiteTitles = listOf("Ergonomics, Controls & Input Consistency"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Mechanics",
                    title = "Resource & Economy Fundamentals",
                    summary = "Track cooldowns, upgrades, and objective timers so every trade yields net value.",
                    objectives = listOf(
                        "Maintain consistent resource income across early phases",
                        "Avoid wasting high-cooldown abilities on low-value moments"
                    ),
                    prerequisiteTitles = listOf("Spatial Positioning & Risk Management"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Tempo & Awareness",
                    title = "Information Gathering & Map Awareness",
                    summary = "Scan minimap/UI cues at fixed intervals to predict opponent rotations and ambushes.",
                    objectives = listOf(
                        "Check map state every 5-8 seconds as an automatic habit",
                        "Infer missing opponent locations from last seen timestamps"
                    ),
                    prerequisiteTitles = listOf("Resource & Economy Fundamentals"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Tempo & Awareness",
                    title = "Structured VOD Self-Review",
                    summary = "Review your own replays focusing strictly on your first 3 deaths or turning points.",
                    objectives = listOf(
                        "Pinpoint whether errors came from mechanics, info, or timing",
                        "Pick a single corrective focus for your next 5 matches"
                    ),
                    prerequisiteTitles = listOf("Information Gathering & Map Awareness"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Tempo & Awareness",
                    title = "Tempo, Win Conditions & Team Synergy",
                    summary = "Align plays around your composition's power spikes rather than forcing random skirmishes.",
                    objectives = listOf(
                        "Identify each side's win condition before the mid-game",
                        "Communicate concise, actionable callouts without clutter"
                    ),
                    prerequisiteTitles = listOf("Structured VOD Self-Review"),
                    estimatedMinutes = 35
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Competitive Edge",
                    title = "Mindgames, Adaptation & Baiting",
                    summary = "Condition opponents early and break your own patterns before high-leverage rounds.",
                    objectives = listOf(
                        "Track opponent tendencies over a match and counter-adjust",
                        "Execute multi-layer feints and tempo switches calmly"
                    ),
                    prerequisiteTitles = listOf("Tempo, Win Conditions & Team Synergy"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Competitive Edge",
                    title = "Mental Resilience & Peak-State Routines",
                    summary = "Prevent autopilot and tilt spirals with intentional reset rituals between matches.",
                    objectives = listOf(
                        "Apply a strict 2-loss pause rule to protect decision quality",
                        "Sustain high focus across marathon or tournament sets"
                    ),
                    prerequisiteTitles = listOf("Mindgames, Adaptation & Baiting"),
                    estimatedMinutes = 30
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "gaming_mechanics_warmup",
                    title = "Focused Mechanics & Awareness Warmup",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Run 5 minutes of slow, ultra-accurate movement/aim or execution drills",
                        "Run 5 minutes at game-speed transitions and combo chains",
                        "Play 1 practice round with a timer cue to check map/resources every 6 seconds"
                    ),
                    targetOutcome = "Crisp inputs and fewer cold-start mistakes"
                ),
                PracticeRoutineTemplate(
                    id = "gaming_vod_block",
                    title = "One-Focus Ranked Block + VOD Audit",
                    cadence = "4x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Choose ONE micro-habit goal before queuing",
                        "Play 1-2 focused matches without autopilot",
                        "Inspect your first 3 mistakes in replay and log the preventable trigger"
                    ),
                    targetOutcome = "Faster skill transfer and rapid rank consistency"
                ),
                PracticeRoutineTemplate(
                    id = "gaming_adaptation_review",
                    title = "High-Leverage Clutch & Pattern Study",
                    cadence = "2x/week • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Study 1 pro/high-elo POV in your exact role or matchup",
                        "Note 3 positional adjustments they make 15 seconds before objectives",
                        "Rehearse 1 adaptation drill in custom/practice mode"
                    ),
                    targetOutcome = "Proactive macro control and sharp mid-match adaptation"
                )
            )
        ),

        SkillTemplate(
            id = "rubiks_cube",
            name = "Rubik's Cube",
            category = SkillCategory.MIND_STRATEGY,
            tagline = "Layer-by-layer solves, intuitive F2L, 2-look OLL/PLL, fingertricks, and lookahead.",
            defaultGoal = "Progress from first solved cube to fluid sub-20 second CFOP speedsolving",
            searchAliases = listOf("speedcubing", "cfop", "f2l", "3x3"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • First Solves",
                    title = "Cube Notation & Daisy Cross",
                    summary = "Read R, U, L, F, D, B and prime/double moves effortlessly while building a clean white cross.",
                    objectives = listOf(
                        "Execute standard cube notation smoothly without pausing",
                        "Align the bottom cross directly to center colors"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • First Solves",
                    title = "First Two Layers (Beginner Method)",
                    summary = "Insert first-layer corners and middle-layer edges using simple repeatable triggers.",
                    objectives = listOf(
                        "Perform right and left 4-move triggers smoothly",
                        "Complete the first two layers reliably without peeking at guides"
                    ),
                    prerequisiteTitles = listOf("Cube Notation & Daisy Cross"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • First Solves",
                    title = "Beginner Last Layer Completion",
                    summary = "Orient and permute yellow edges and corners to finish complete solves consistently.",
                    objectives = listOf(
                        "Solve the full 3x3 cube unassisted under 2 minutes",
                        "Avoid cube drops with balanced two-hand grip resets"
                    ),
                    prerequisiteTitles = listOf("First Two Layers (Beginner Method)"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • CFOP Transition",
                    title = "Bottom Cross in 8 Moves & Fingertricks",
                    summary = "Plan the entire cross during 15-second inspection and execute U/R/F moves with index/ring fingers.",
                    objectives = listOf(
                        "Solve the cross on the bottom in 8 moves or fewer",
                        "Eliminate whole-cube rotations during fingertrick triggers"
                    ),
                    prerequisiteTitles = listOf("Beginner Last Layer Completion"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • CFOP Transition",
                    title = "Intuitive F2L Pair Building",
                    summary = "Pair corners and edges simultaneously in the top layer rather than solving them separately.",
                    objectives = listOf(
                        "Solve all 4 F2L slots intuitively including back-slot insertions",
                        "Break sub-45 second averages reliably"
                    ),
                    prerequisiteTitles = listOf("Bottom Cross in 8 Moves & Fingertricks"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • CFOP Transition",
                    title = "4-Look Last Layer (2-Look OLL + 2-Look PLL)",
                    summary = "Master the compact set of 16 essential last-layer algorithms for fast finishes.",
                    objectives = listOf(
                        "Recognize all 7 OLL cross cases without extra AUF moves",
                        "Execute T, J, Y, U, H, and Z permutations cleanly"
                    ),
                    prerequisiteTitles = listOf("Intuitive F2L Pair Building"),
                    estimatedMinutes = 40
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Sub-20 Speedcubing",
                    title = "Slow-Turning F2L Lookahead",
                    summary = "Turn at steady metronome speed so your eyes track the next F2L pair while hands solve the current one.",
                    objectives = listOf(
                        "Eliminate >0.5s pauses between F2L pairs during untimed solves",
                        "Insert pairs cleanly into back slots to keep front pieces visible"
                    ),
                    prerequisiteTitles = listOf("4-Look Last Layer (2-Look OLL + 2-Look PLL)"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Sub-20 Speedcubing",
                    title = "Full PLL & Efficient Cross-to-F2L Transition",
                    summary = "Drill all 21 PLL recognition angles and inspect cross + first pair before starting the timer.",
                    objectives = listOf(
                        "Recognize every PLL from two adjacent faces",
                        "Predict first F2L pair location during 15-second inspection"
                    ),
                    prerequisiteTitles = listOf("Slow-Turning F2L Lookahead"),
                    estimatedMinutes = 45
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "cube_fingertrick_cross",
                    title = "Blind Cross & Fingertrick Warmup",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Inspect a scrambled cross for up to 20 seconds, close eyes, and execute it",
                        "Run 20 repetitions of R U R' U' and L' U' L U with clean fingerflicks",
                        "Do 5 untimed relaxed solves focusing on zero regrips"
                    ),
                    targetOutcome = "Fluid turning mechanics and reliable bottom-cross solving"
                ),
                PracticeRoutineTemplate(
                    id = "cube_f2l_metronome",
                    title = "Slow Lookahead & Algorithm Drill",
                    cadence = "5x/week • 20 min",
                    focusStage = "Intermediate",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Do 5 slow solves with zero pauses between cross and F2L slots",
                        "Drill 3 target OLL/PLL algorithms 10 times each for muscle memory",
                        "Log an Average of 5 (Ao5) and note which stage cost the most time"
                    ),
                    targetOutcome = "Fewer pauses and faster last-layer recognition"
                ),
                PracticeRoutineTemplate(
                    id = "cube_ao12_audit",
                    title = "Two-Sided PLL + Ao12 Session",
                    cadence = "4x/week • 25 min",
                    focusStage = "Advanced",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "Practice 10 solves planning Cross + tracking 1st F2L corner in inspection",
                        "Drill 2-sided PLL recognition flashcards/scrambles for 5 minutes",
                        "Complete a timed Ao12 and review your slowest 2 splits"
                    ),
                    targetOutcome = "Consistent sub-20 rhythm and crisp lookahead"
                )
            )
        ),

        SkillTemplate(
            id = "reading",
            name = "Reading",
            category = SkillCategory.MIND_STRATEGY,
            tagline = "Active comprehension, flexible reading pace, structural skimming, and lasting synthesis.",
            defaultGoal = "Read faster with deeper comprehension, sharp critical retention, and usable personal notes",
            searchAliases = listOf("speed reading", "comprehension", "active reading", "books"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Focus & Mechanics",
                    title = "Eliminating Regression & Visual Pacing",
                    summary = "Use a smooth visual pointer and wider eye fixations to reduce habitual backtracking.",
                    objectives = listOf(
                        "Track lines smoothly with a finger or card to stop mindless re-reading",
                        "Measure baseline words-per-minute alongside comprehension recall"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Focus & Mechanics",
                    title = "Inspectional Skimming Before Deep Reading",
                    summary = "Preview table of contents, headings, and chapter summaries in 5 minutes to build a mental map.",
                    objectives = listOf(
                        "Form 3 guiding questions before reading any non-fiction chapter",
                        "Identify which chapters merit deep study vs quick scanning"
                    ),
                    prerequisiteTitles = listOf("Eliminating Regression & Visual Pacing"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Focus & Mechanics",
                    title = "Sustainable Daily Reading Habit",
                    summary = "Design friction-free reading blocks that protect deep immersion away from notifications.",
                    objectives = listOf(
                        "Establish a consistent 20-minute distraction-free reading ritual",
                        "Track finished pages and key questions cleanly"
                    ),
                    prerequisiteTitles = listOf("Inspectional Skimming Before Deep Reading"),
                    estimatedMinutes = 20
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Analytical Reading",
                    title = "Structural Outline & Author Argument Mapping",
                    summary = "Distill what problem the book solves, its core claims, and the evidence supporting each claim.",
                    objectives = listOf(
                        "Summarize an entire chapter in 3 plain-language bullet points",
                        "Separate core arguments from illustrative anecdotes"
                    ),
                    prerequisiteTitles = listOf("Sustainable Daily Reading Habit"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Analytical Reading",
                    title = "Marginalia & Progressive Summarization",
                    summary = "Capture concise margin cues and convert highlights into permanent atomic notes.",
                    objectives = listOf(
                        "Mark agreements, counter-questions, and cross-references concisely",
                        "Distill highlights into your own words within 24 hours"
                    ),
                    prerequisiteTitles = listOf("Structural Outline & Author Argument Mapping"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Analytical Reading",
                    title = "Gear-Shifting Speed by Text Difficulty",
                    summary = "Modulate reading speed intentionally between narrative prose, technical manuals, and dense philosophy.",
                    objectives = listOf(
                        "Accelerate through familiar context without losing main ideas",
                        "Slow down intentionally on dense definitions and proofs"
                    ),
                    prerequisiteTitles = listOf("Marginalia & Progressive Summarization"),
                    estimatedMinutes = 25
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Syntopical Mastery",
                    title = "Syntopical Cross-Book Comparison",
                    summary = "Read 2-3 books on one theme side-by-side to map agreements, tensions, and blind spots.",
                    objectives = listOf(
                        "Construct a shared vocabulary across multiple authors",
                        "Synthesize a written brief comparing competing viewpoints"
                    ),
                    prerequisiteTitles = listOf("Gear-Shifting Speed by Text Difficulty"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Syntopical Mastery",
                    title = "Long-Term Idea Recall & Application",
                    summary = "Turn reading into real output through spaced note reviews and teaching summaries.",
                    objectives = listOf(
                        "Recall top insights from books read 30+ days ago cleanly",
                        "Apply one concrete mental model from each book in practice"
                    ),
                    prerequisiteTitles = listOf("Syntopical Cross-Book Comparison"),
                    estimatedMinutes = 30
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "reading_paced_sprint",
                    title = "Visual Pacer & Recall Check",
                    cadence = "Daily • 20 min",
                    focusStage = "Beginner",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Skim chapter headings for 2 minutes and write 2 questions to answer",
                        "Read for 15 minutes using a finger/card pacer without backtracking",
                        "Close the book and write a 3-sentence memory summary"
                    ),
                    targetOutcome = "Faster reading flow with stronger immediate recall"
                ),
                PracticeRoutineTemplate(
                    id = "reading_feynman_notes",
                    title = "Chapter Distillation & Note Synthesis",
                    cadence = "4x/week • 25 min",
                    focusStage = "Intermediate",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "Read one dense section actively with minimal underlining",
                        "Extract the main claim + supporting evidence in your own words",
                        "Write one critique or real-world link to another idea you know"
                    ),
                    targetOutcome = "Durable conceptual retention instead of passive highlighting"
                ),
                PracticeRoutineTemplate(
                    id = "reading_syntopical_brief",
                    title = "Cross-Source Synthesis Drill",
                    cadence = "Weekly • 35 min",
                    focusStage = "Advanced",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Pull passages on the same question from two different books/essays",
                        "List where the authors agree, clash, and talk past each other",
                        "Write a concise 200-word synthesis capturing your own conclusion"
                    ),
                    targetOutcome = "Independent critical synthesis across multiple texts"
                )
            )
        )
    )

    val creativeAndExpressionSkills: List<SkillTemplate> = listOf(
        SkillTemplate(
            id = "drawing",
            name = "Drawing",
            category = SkillCategory.CREATIVE_EXPRESSION,
            tagline = "Line confidence, 3D construction, proportion measurement, perspective, and light-shadow values.",
            defaultGoal = "Draw objects, figures, and scenes convincingly from reference and imagination",
            searchAliases = listOf("sketching", "perspective", "anatomy", "portrait"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Line & Form",
                    title = "Shoulder Lines, Ellipses & Contour Control",
                    summary = "Replace hesitant hairy lines with confident strokes drawn smoothly from the elbow and shoulder.",
                    objectives = listOf(
                        "Ghost and draw straight lines between target dots cleanly",
                        "Control ellipse degree and minor-axis alignment consistently"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Line & Form",
                    title = "3D Primitive Construction & Cross-Contours",
                    summary = "See every complex subject as interlocking boxes, cylinders, and spheres in 3D space.",
                    objectives = listOf(
                        "Rotate boxes and cylinders convincingly at multiple angles",
                        "Wrap organic cross-contour lines around curved forms"
                    ),
                    prerequisiteTitles = listOf("Shoulder Lines, Ellipses & Contour Control"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Line & Form",
                    title = "Sight-Size Proportions & Negative Space",
                    summary = "Measure angles, plumb lines, and negative shapes accurately before rendering details.",
                    objectives = listOf(
                        "Establish accurate gesture and bounding proportions in 2 minutes",
                        "Use negative space checks to catch proportional drift early"
                    ),
                    prerequisiteTitles = listOf("3D Primitive Construction & Cross-Contours"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Perspective & Value",
                    title = "1-, 2-, and 3-Point Perspective Environments",
                    summary = "Anchor horizon line, vanishing points, and foreshortening so scenes feel grounded and solid.",
                    objectives = listOf(
                        "Construct interior and architectural forms with accurate convergence",
                        "Subdivide perspective planes proportionally for repeating elements"
                    ),
                    prerequisiteTitles = listOf("Sight-Size Proportions & Negative Space"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Perspective & Value",
                    title = "Light Logic & 5-Value Shading",
                    summary = "Separate light and shadow families cleanly using core shadow, cast shadow, and reflected light.",
                    objectives = listOf(
                        "Group shadows into unified dark shapes before midtone details",
                        "Render form turning smoothly across edges"
                    ),
                    prerequisiteTitles = listOf("1-, 2-, and 3-Point Perspective Environments"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Perspective & Value",
                    title = "Dynamic Gesture & Figure Structure",
                    summary = "Capture energy and weight balance in 60-second gestures before layering ribcage and pelvis masses.",
                    objectives = listOf(
                        "Draw expressive line-of-action poses cleanly in 1-2 minutes",
                        "Attach limbs and head landmarks proportionally on simple mannequins"
                    ),
                    prerequisiteTitles = listOf("Light Logic & 5-Value Shading"),
                    estimatedMinutes = 40
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Visual Storytelling",
                    title = "Composition, Focal Hierarchy & Edge Control",
                    summary = "Direct the viewer's eye using contrast, silhouette clarity, and selective rendering.",
                    objectives = listOf(
                        "Explore 4 thumbnail compositions before committing to a piece",
                        "Use lost, soft, and crisp edges intentionally to create depth"
                    ),
                    prerequisiteTitles = listOf("Dynamic Gesture & Figure Structure"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Visual Storytelling",
                    title = "Drawing From Imagination & Visual Library",
                    summary = "Combine observational studies into original characters, props, and scenes without stiff copying.",
                    objectives = listOf(
                        "Build a subject visual library sheet from 5 focused studies",
                        "Produce an original multi-element illustration from thumbnail to finish"
                    ),
                    prerequisiteTitles = listOf("Composition, Focal Hierarchy & Edge Control"),
                    estimatedMinutes = 45
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "drawing_line_warmup",
                    title = "Line Confidence & 3D Box Warmup",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Fill half a page with ghosted straight lines and aligned ellipses from the shoulder",
                        "Draw 8 rotated boxes and cylinders with clean intersections",
                        "Complete one 5-minute blind or slow-contour observational sketch"
                    ),
                    targetOutcome = "Steady confident line quality and stronger 3D spatial intuition"
                ),
                PracticeRoutineTemplate(
                    id = "drawing_gesture_value",
                    title = "Gesture + 2-Value Study Block",
                    cadence = "4x/week • 30 min",
                    focusStage = "Intermediate",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Do ten 60-second gesture sketches capturing weight and flow",
                        "Pick one photo or still life and block in pure light vs shadow shapes only",
                        "Compare proportions with a quick overlay check and fix one major error"
                    ),
                    targetOutcome = "Faster proportional accuracy and readable shadow design"
                ),
                PracticeRoutineTemplate(
                    id = "drawing_thumbnail_study",
                    title = "Thumbnail Composition & Imagination Pass",
                    cadence = "3x/week • 35 min",
                    focusStage = "Advanced",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Sketch 4 small 3-value compositional thumbnails for a single scene idea",
                        "Choose the strongest silhouette and push foreground/midground/background depth",
                        "Spot-reference one tricky form from life to refine accuracy"
                    ),
                    targetOutcome = "Cohesive visual storytelling and confident original drawing"
                )
            )
        ),

        SkillTemplate(
            id = "painting",
            name = "Painting",
            category = SkillCategory.CREATIVE_EXPRESSION,
            tagline = "Value control, color temperature, brushwork economy, and layered atmosphere.",
            defaultGoal = "Paint expressive, luminous studies with harmonious color and confident brush handling",
            searchAliases = listOf("watercolor", "acrylic", "oil painting", "color theory"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Materials & Value",
                    title = "Brush Control, Water/Paint Load & Edges",
                    summary = "Master pigment consistency and brushwork pressure before mixing complex palettes.",
                    objectives = listOf(
                        "Create smooth gradations, crisp edges, and soft lost transitions",
                        "Mix paint cleanly on the palette without overworking the surface"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Materials & Value",
                    title = "Monochrome Value Studies (Grisaille)",
                    summary = "Paint compelling light and depth using a single dark pigment plus surface light/white.",
                    objectives = listOf(
                        "Establish a clear 4-to-5 step value structure before adding detail",
                        "Keep light shapes luminous and shadow shapes unified"
                    ),
                    prerequisiteTitles = listOf("Brush Control, Water/Paint Load & Edges"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Materials & Value",
                    title = "Limited Split-Primary Palette Mixing",
                    summary = "Mix rich neutrals, warm shadows, and clean chromas using a disciplined 6-color palette.",
                    objectives = listOf(
                        "Predict hue, chroma, and value shifts when mixing complements",
                        "Avoid muddy colors by mixing intentionally"
                    ),
                    prerequisiteTitles = listOf("Monochrome Value Studies (Grisaille)"),
                    estimatedMinutes = 35
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Color & Light",
                    title = "Warm vs Cool Color Temperature",
                    summary = "Use temperature shifts along shadow edges and light planes to make paintings vibrate naturally.",
                    objectives = listOf(
                        "Pair cool light with warm shadows (and vice versa) cohesively",
                        "Control saturation so neutral backgrounds make focal colors sing"
                    ),
                    prerequisiteTitles = listOf("Limited Split-Primary Palette Mixing"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Color & Light",
                    title = "Big-to-Small Mass Blocking & Alla Prima",
                    summary = "Work from broad color masses down to crisp focal accents in a single energized sitting.",
                    objectives = listOf(
                        "Cover the canvas early with big accurate value-color blocks",
                        "Finish 30-minute small studies without noodling details"
                    ),
                    prerequisiteTitles = listOf("Warm vs Cool Color Temperature"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Color & Light",
                    title = "Atmospheric Depth & Still-Life Realism",
                    summary = "Control aerial perspective, cast shadow warmth, and surface textures like glass, foliage, and fabric.",
                    objectives = listOf(
                        "Shift distant planes lighter, cooler, and lower in contrast",
                        "Suggest complex textures economically with directional strokes"
                    ),
                    prerequisiteTitles = listOf("Big-to-Small Mass Blocking & Alla Prima"),
                    estimatedMinutes = 40
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Voice & Composition",
                    title = "Color Keys, Mood & Focal Economy",
                    summary = "Design high-key, low-key, and limited-harmony paintings that communicate emotion immediately.",
                    objectives = listOf(
                        "Plan value and temperature dominance before touching the brush",
                        "Reserve highest chroma and sharpest edges strictly for the focal center"
                    ),
                    prerequisiteTitles = listOf("Atmospheric Depth & Still-Life Realism"),
                    estimatedMinutes = 45
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Voice & Composition",
                    title = "Master Copies & Personal Series",
                    summary = "Reverse-engineer master brushwork and complete a cohesive 3-painting personal study series.",
                    objectives = listOf(
                        "Extract palette and edge strategy from a chosen masterwork",
                        "Critique and unify a finished painting series cleanly"
                    ),
                    prerequisiteTitles = listOf("Color Keys, Mood & Focal Economy"),
                    estimatedMinutes = 50
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "painting_color_swatch",
                    title = "Color Mixing & Monochrome Value Mini",
                    cadence = "Daily • 20 min",
                    focusStage = "Beginner",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Mix a 5-step value strip and 3 muted neutral greys from primaries",
                        "Paint one 10-minute 3x4 inch monochrome study of a simple object",
                        "Squint at your study to check if light and shadow read cleanly"
                    ),
                    targetOutcome = "Clean pigment control and trustworthy value judgment"
                ),
                PracticeRoutineTemplate(
                    id = "painting_timed_study",
                    title = "30-Minute Alla Prima Color Study",
                    cadence = "3x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Set a strict 30-minute timer to prevent over-blending",
                        "Block big warm/cool masses in the first 10 minutes with your largest brush",
                        "Add only 5-8 crisp focal brushstrokes in the final 5 minutes"
                    ),
                    targetOutcome = "Bold brushwork economy and confident color temperature"
                ),
                PracticeRoutineTemplate(
                    id = "painting_key_study",
                    title = "Master Key Analysis & Edge Polish",
                    cadence = "2x/week • 45 min",
                    focusStage = "Advanced",
                    durationMinutes = 45,
                    drillSteps = listOf(
                        "Pick a reference and paint two small color-key variations (warm vs cool)",
                        "Soften 70% of secondary edges so the focal area pops naturally",
                        "Step back 6 feet and record one adjustment note for next session"
                    ),
                    targetOutcome = "Intentional mood, atmospheric depth, and gallery-level focus"
                )
            )
        ),

        SkillTemplate(
            id = "musical_instruments",
            name = "Musical Instruments",
            category = SkillCategory.CREATIVE_EXPRESSION,
            tagline = "Rhythm lock, clean technique, ear training, repertoire fluency, and expressive phrasing.",
            defaultGoal = "Play clean, expressive music in time with confident ear, rhythm, and musical phrasing",
            searchAliases = listOf("guitar", "piano", "violin", "drums", "vocals", "music"),
            variantLabel = "Instrument",
            variants = listOf("Guitar", "Piano", "Violin", "Drums", "Vocals"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Posture & Pulse",
                    title = "Ergonomics, Tone Production & Relaxed Grip",
                    summary = "Produce a warm, tension-free sound cleanly while keeping wrists, shoulders, and breathing relaxed.",
                    objectives = listOf(
                        "Hold the instrument or voice setup without unnecessary tension",
                        "Produce clear, consistent open tones and steady dynamics"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Posture & Pulse",
                    title = "Internalizing Pulse & Metronome Subdivisions",
                    summary = "Lock quarter, eighth, and triplet rhythms cleanly to an internal and metronome pulse.",
                    objectives = listOf(
                        "Clap and play simple rhythmic motifs at 60-80 BPM accurately",
                        "Stay anchored across brief silent bars without rushing"
                    ),
                    prerequisiteTitles = listOf("Ergonomics, Tone Production & Relaxed Grip"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Posture & Pulse",
                    title = "Foundational Shapes, Scales & First Song",
                    summary = "Connect essential beginner fingerings or chord transitions smoothly into one complete piece.",
                    objectives = listOf(
                        "Transition cleanly between core foundational patterns",
                        "Perform a beginner piece start-to-finish without stopping"
                    ),
                    prerequisiteTitles = listOf("Internalizing Pulse & Metronome Subdivisions"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Technique & Ear",
                    title = "Slow-to-Tempo Chunking & Articulation",
                    summary = "Isolate tricky 2-bar passages at 60% speed to bake precision before nudging tempo up.",
                    objectives = listOf(
                        "Spot and loop exact transition bottlenecks cleanly",
                        "Shape staccato, legato, accents, and clean dynamic contrast"
                    ),
                    prerequisiteTitles = listOf("Foundational Shapes, Scales & First Song"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Technique & Ear",
                    title = "Interval & Chord Quality Ear Training",
                    summary = "Recognize common intervals, major/minor/7th chords, and simple bass movements by ear.",
                    objectives = listOf(
                        "Sing back root notes and common intervals cleanly",
                        "Transcribe a simple 4-bar melody by ear without charts"
                    ),
                    prerequisiteTitles = listOf("Slow-to-Tempo Chunking & Articulation"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Technique & Ear",
                    title = "Sight-Reading & Harmonic Fluency",
                    summary = "Navigate keys, chord progressions (I-IV-V-vi, ii-V-I), and lead sheets smoothly.",
                    objectives = listOf(
                        "Play diatonic chord families across multiple keys",
                        "Comp or accompany a steady groove smoothly"
                    ),
                    prerequisiteTitles = listOf("Interval & Chord Quality Ear Training"),
                    estimatedMinutes = 35
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Artistry & Stage",
                    title = "Expressive Phrasing & Improvisation",
                    summary = "Phrase melodies like human breath, target chord tones intentionally, and create tension-release arcs.",
                    objectives = listOf(
                        "Outline chord changes clearly during melodic improvisation",
                        "Record and critique phrasing dynamics like a producer"
                    ),
                    prerequisiteTitles = listOf("Sight-Reading & Harmonic Fluency"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Artistry & Stage",
                    title = "Performance Readiness & Repertoire Polish",
                    summary = "Simulate live first-take pressure cleanly and recover gracefully from micro-slips.",
                    objectives = listOf(
                        "Deliver a cold one-take recording of a full repertoire piece",
                        "Maintain groove and stage composure under pressure"
                    ),
                    prerequisiteTitles = listOf("Expressive Phrasing & Improvisation"),
                    estimatedMinutes = 40
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "music_tone_metronome",
                    title = "Tone, Pulse & Clean Transition Drill",
                    cadence = "Daily • 20 min",
                    focusStage = "Beginner",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "5 min: Warm up slow long tones/finger independence at 60 BPM",
                        "8 min: Loop one tricky transition cleanly 5 times in a row before speeding up",
                        "7 min: Play your target piece straight through without stopping for small slips"
                    ),
                    targetOutcome = "Clean tone, relaxed hands, and rock-solid timing"
                ),
                PracticeRoutineTemplate(
                    id = "music_ear_chunking",
                    title = "2-Bar Chunking + Ear Transcription",
                    cadence = "5x/week • 30 min",
                    focusStage = "Intermediate",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Identify the hardest 2 bars of your piece and drill at 65% tempo",
                        "Spend 8 minutes figuring out a short riff or chorus purely by ear",
                        "Add deliberate dynamics (soft verse, strong climax) to one section"
                    ),
                    targetOutcome = "Faster passage mastery and stronger musical ear"
                ),
                PracticeRoutineTemplate(
                    id = "music_onetake_studio",
                    title = "Cold One-Take Recording & Critique",
                    cadence = "3x/week • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Hit record and perform a full piece cold in a single take",
                        "Listen back without touching the instrument and mark 2 phrasing fixes",
                        "Practice 10 minutes of targeted improvisation over a backing groove"
                    ),
                    targetOutcome = "Stage-ready consistency and personal musical voice"
                )
            )
        ),

        SkillTemplate(
            id = "handwriting",
            name = "Handwriting",
            category = SkillCategory.CREATIVE_EXPRESSION,
            tagline = "Relaxed grip, uniform x-height, spacing rhythm, and legible speed or cursive grace.",
            defaultGoal = "Transform handwriting into clean, effortless, consistently spaced penmanship at natural speed",
            searchAliases = listOf("penmanship", "cursive", "calligraphy", "lettering"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Posture & Mechanics",
                    title = "Relaxed Tripod Grip & Whole-Arm Glide",
                    summary = "Release death-grip finger tension and let the forearm pivot smoothly across the page.",
                    objectives = listOf(
                        "Hold pen lightly without white knuckles or finger cramping",
                        "Align paper angle naturally to match wrist travel"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 15
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Posture & Mechanics",
                    title = "Uniform X-Height & Baseline Discipline",
                    summary = "Anchor every letter consistently on the baseline with balanced ascenders and descenders.",
                    objectives = listOf(
                        "Maintain even letter height across full sentences",
                        "Keep downstrokes parallel at a consistent slant"
                    ),
                    prerequisiteTitles = listOf("Relaxed Tripod Grip & Whole-Arm Glide"),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Posture & Mechanics",
                    title = "Core Letter Families & Counters",
                    summary = "Group alphabet forms by shared ovals, arches, and stems for clean symmetry.",
                    objectives = listOf(
                        "Shape clean open ovals in a, d, g, o, q without collapsing",
                        "Keep arches crisp in n, m, h, r, u"
                    ),
                    prerequisiteTitles = listOf("Uniform X-Height & Baseline Discipline"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Rhythm & Legibility",
                    title = "Intra-Letter & Word Spacing Harmony",
                    summary = "Create balanced white space inside letters and between words so pages read effortlessly.",
                    objectives = listOf(
                        "Keep word spacing equal to roughly one lowercase 'o' width",
                        "Prevent letter crowding at the ends of lines"
                    ),
                    prerequisiteTitles = listOf("Core Letter Families & Counters"),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Rhythm & Legibility",
                    title = "Fluid Cursive Joins & Ligatures",
                    summary = "Connect high-frequency letter pairs smoothly without jagged pen lifts.",
                    objectives = listOf(
                        "Join tricky transitions like b-r, o-n, v-e, w-r cleanly",
                        "Eliminate ambiguous e/i and n/u confusions"
                    ),
                    prerequisiteTitles = listOf("Intra-Letter & Word Spacing Harmony"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Rhythm & Legibility",
                    title = "Note-Taking Speed Without Sloppiness",
                    summary = "Preserve letter clarity and neat layout while writing rapidly during meetings or lectures.",
                    objectives = listOf(
                        "Maintain 80%+ slant and height consistency at fast writing pace",
                        "Use crisp headings and margin spacing for visual hierarchy"
                    ),
                    prerequisiteTitles = listOf("Fluid Cursive Joins & Ligatures"),
                    estimatedMinutes = 25
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Signature Craft",
                    title = "Expressive Italic or Spencerian Flourishes",
                    summary = "Add subtle rhythm, weight variation, and tasteful capitals for correspondence and journals.",
                    objectives = listOf(
                        "Control subtle entry/exit strokes cleanly",
                        "Harmonize signature and display capitals proportionally"
                    ),
                    prerequisiteTitles = listOf("Note-Taking Speed Without Sloppiness"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Signature Craft",
                    title = "Long-Form Page Layout & Endurance",
                    summary = "Write multi-page letters or notebooks cleanly with straight margins and zero fatigue.",
                    objectives = listOf(
                        "Hold steady visual margins on unruled paper",
                        "Complete a full neatly composed handwritten letter smoothly"
                    ),
                    prerequisiteTitles = listOf("Expressive Italic or Spencerian Flourishes"),
                    estimatedMinutes = 30
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "handwriting_ovals_drill",
                    title = "Warmup Loops, Slant & Pangram Sheet",
                    cadence = "Daily • 12 min",
                    focusStage = "Beginner",
                    durationMinutes = 12,
                    drillSteps = listOf(
                        "Fill 2 lines with relaxed connected ovals and parallel slanted strokes",
                        "Write one targeted letter family (a, d, g, q, o) slowly focusing on uniform height",
                        "Copy a pangram twice and circle your two cleanest and two weakest letters"
                    ),
                    targetOutcome = "Even letter height, calmer grip, and cleaner letterforms"
                ),
                PracticeRoutineTemplate(
                    id = "handwriting_speed_audit",
                    title = "Timed Legibility & Join Rhythm",
                    cadence = "4x/week • 15 min",
                    focusStage = "Intermediate",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Write a short paragraph at comfortable pace paying attention to word gaps",
                        "Rewrite the same paragraph 25% faster while guarding open counters",
                        "Drill the 3 clumsiest letter pairs from that paragraph cleanly"
                    ),
                    targetOutcome = "Fast everyday writing that stays crisp and readable"
                ),
                PracticeRoutineTemplate(
                    id = "handwriting_unruled_page",
                    title = "Unruled Page Alignment & Italic Polish",
                    cadence = "3x/week • 20 min",
                    focusStage = "Advanced",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Write a half-page passage on blank paper aiming for straight invisible lines",
                        "Practice 5 balanced capital letter variations cleanly",
                        "Compare left/right margins and rhythm consistency at arm's length"
                    ),
                    targetOutcome = "Graceful page balance and effortless long-form penmanship"
                )
            )
        ),

        SkillTemplate(
            id = "writing_publishing_books",
            name = "Writing & Publishing Books",
            category = SkillCategory.CREATIVE_EXPRESSION,
            tagline = "Premise design, chapter architecture, daily drafting, developmental editing, and book launch.",
            defaultGoal = "Plan, draft, revise, and publish a polished fiction or non-fiction book from start to finish",
            searchAliases = listOf("author", "novel", "non-fiction", "self publishing", "editing"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Concept & Outline",
                    title = "Core Premise, Audience & Book Promise",
                    summary = "Define what transformation or emotional journey your book delivers and who it serves.",
                    objectives = listOf(
                        "Write a tight 2-sentence hook and reader promise",
                        "Position your book cleanly against 3 comparable titles"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Concept & Outline",
                    title = "Chapter Beat Sheet & Narrative Arc",
                    summary = "Architect scenes or chapters with clear turning points, stakes, and logical flow.",
                    objectives = listOf(
                        "Map a complete chapter-by-chapter outline before drafting",
                        "Ensure every chapter earns its place by advancing the promise"
                    ),
                    prerequisiteTitles = listOf("Core Premise, Audience & Book Promise"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Concept & Outline",
                    title = "Drafting Momentum & Separating Editor Mode",
                    summary = "Establish sustainable word-count sprints while saving heavy line editing for revision passes.",
                    objectives = listOf(
                        "Draft 500-1,000 clean words per session using outline prompts",
                        "Track progress consistently toward a finished ugly-first draft"
                    ),
                    prerequisiteTitles = listOf("Chapter Beat Sheet & Narrative Arc"),
                    estimatedMinutes = 35
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Craft & Revision",
                    title = "Voice, Pacing & Scene-Level Tension",
                    summary = "Sharpen openings, strengthen transitions, and cut filler so readers keep turning pages.",
                    objectives = listOf(
                        "Audit chapter hooks and closing cliffhangers or takeaways",
                        "Replace passive exposition with vivid concrete examples or scenes"
                    ),
                    prerequisiteTitles = listOf("Drafting Momentum & Separating Editor Mode"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Craft & Revision",
                    title = "Structural & Developmental Editing",
                    summary = "Diagnose structural sag, pacing bottlenecks, and continuity flaws via a reverse outline.",
                    objectives = listOf(
                        "Build a reverse outline from your completed first draft",
                        "Cut, merge, or reorder chapters fearlessly for clarity"
                    ),
                    prerequisiteTitles = listOf("Voice, Pacing & Scene-Level Tension"),
                    estimatedMinutes = 45
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Craft & Revision",
                    title = "Beta Readers & Line-Level Polish",
                    summary = "Gather structured beta feedback and run dedicated prose-tightening and proofreading passes.",
                    objectives = listOf(
                        "Ask beta readers specific diagnostic questions without defensiveness",
                        "Read key chapters aloud to catch rhythm and phrasing snags"
                    ),
                    prerequisiteTitles = listOf("Structural & Developmental Editing"),
                    estimatedMinutes = 40
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Production & Launch",
                    title = "Interior Formatting, Cover Brief & Metadata",
                    summary = "Prepare clean print/EPUB typography, genre-true cover direction, blurb copy, and BISAC categories.",
                    objectives = listOf(
                        "Write high-converting back-cover copy with clear stakes/value",
                        "Format clean print & reflowable ebook files without layout glitches"
                    ),
                    prerequisiteTitles = listOf("Beta Readers & Line-Level Polish"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Production & Launch",
                    title = "Publishing Pathways & Launch Strategy",
                    summary = "Navigate traditional querying vs indie distribution, ARC readers, ISBNs, and post-launch momentum.",
                    objectives = listOf(
                        "Assemble an ARC review & launch checklist 6 weeks ahead",
                        "Plan sustainable long-tail reader discovery after launch week"
                    ),
                    prerequisiteTitles = listOf("Interior Formatting, Cover Brief & Metadata"),
                    estimatedMinutes = 40
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "books_draft_sprint",
                    title = "500-Word Focused Drafting Sprint",
                    cadence = "Daily • 30 min",
                    focusStage = "Beginner",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Review the next bullet on your chapter outline for 2 minutes",
                        "Draft continuously for 25 minutes without editing prior paragraphs",
                        "Jot a 1-line cliffhanger note showing exactly where tomorrow picks up"
                    ),
                    targetOutcome = "Steady manuscript completion without blank-page paralysis"
                ),
                PracticeRoutineTemplate(
                    id = "books_revision_pass",
                    title = "Single-Lens Revision & Aloud Polish",
                    cadence = "4x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Edit 5 pages focusing on ONE lens only (clarity, tension, or trimming bloat)",
                        "Read the revised opening and closing pages aloud to verify cadence",
                        "Update your chapter status tracker and note structural gaps"
                    ),
                    targetOutcome = "Crisp, engaging prose ready for readers"
                ),
                PracticeRoutineTemplate(
                    id = "books_publish_prep",
                    title = "Blurb, Metadata & Launch Sprint",
                    cadence = "2x/week • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Draft or refine your 150-word book description hook + bullets",
                        "Audit typography/chapter formatting on a sample device screen",
                        "Outreach or follow up with 3 beta/ARC readers or podcasts"
                    ),
                    targetOutcome = "Professional book packaging and smooth release execution"
                )
            )
        ),

        SkillTemplate(
            id = "reading_writing_research_papers",
            name = "Reading & Writing Research Papers",
            category = SkillCategory.CREATIVE_EXPRESSION,
            tagline = "Three-pass paper triage, experimental critique, IMRaD drafting, citations, and peer review.",
            defaultGoal = "Dissect dense academic papers rapidly and write clear, rigorous, publication-ready manuscripts",
            searchAliases = listOf("academic writing", "literature review", "imrad", "latex", "journal"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Rapid Paper Reading",
                    title = "The Three-Pass Reading Method",
                    summary = "Screen titles/abstracts in 5 minutes, inspect figures in 20 minutes, and deep-read only essential papers.",
                    objectives = listOf(
                        "Extract category, context, correctness, contributions, and clarity in Pass 1",
                        "Decide efficiently whether a paper warrants a full deep dive"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Rapid Paper Reading",
                    title = "IMRaD Anatomy & Figure-First Comprehension",
                    summary = "Decode Introduction, Methods, Results, and Discussion while reading data tables critically.",
                    objectives = listOf(
                        "Trace claims directly back to figures, error bars, and sample details",
                        "Spot missing baselines or overstated conclusions"
                    ),
                    prerequisiteTitles = listOf("The Three-Pass Reading Method"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Rapid Paper Reading",
                    title = "Citation Matrix & Literature Synthesis",
                    summary = "Organize 10-20 papers cleanly by research question, dataset, method, and open limitations.",
                    objectives = listOf(
                        "Summarize papers in standardized 5-bullet synthesis cards",
                        "Spot genuine research gaps across competing approaches"
                    ),
                    prerequisiteTitles = listOf("IMRaD Anatomy & Figure-First Comprehension"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Manuscript Craft",
                    title = "Framing the Problem & Contribution Claims",
                    summary = "Open with crisp stakes, narrow cleanly to the gap, and state verifiable contributions clearly.",
                    objectives = listOf(
                        "Write a compelling 4-paragraph Introduction funnel",
                        "State explicit, falsifiable claims backed by exact experiments"
                    ),
                    prerequisiteTitles = listOf("Citation Matrix & Literature Synthesis"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Manuscript Craft",
                    title = "Reproducible Methods & Clear Visual Storytelling",
                    summary = "Document protocols, hyperparameters, and ablations clearly with self-contained figure captions.",
                    objectives = listOf(
                        "Write figure captions that convey takeaway + sample size clearly",
                        "Ensure another researcher could replicate the setup unambiguously"
                    ),
                    prerequisiteTitles = listOf("Framing the Problem & Contribution Claims"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Manuscript Craft",
                    title = "Tight Scholarly Prose & Honest Limitations",
                    summary = "Eliminate vague hedging, nominalizations, and hype while addressing threats to validity candidly.",
                    objectives = listOf(
                        "Replace wordy passive constructions with crisp active clarity",
                        "Present limitations constructively alongside future work"
                    ),
                    prerequisiteTitles = listOf("Reproducible Methods & Clear Visual Storytelling"),
                    estimatedMinutes = 35
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Peer Review & Impact",
                    title = "Writing Constructive Peer Reviews",
                    summary = "Evaluate novelty, methodology soundness, and statistical rigor fairly without nitpicking trivia.",
                    objectives = listOf(
                        "Separate major methodological flaws from minor presentation fixes",
                        "Propose actionable validation experiments in reviews"
                    ),
                    prerequisiteTitles = listOf("Tight Scholarly Prose & Honest Limitations"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Peer Review & Impact",
                    title = "Rebuttals, Camera-Ready Polish & Preprints",
                    summary = "Respond clearly to reviewer concerns point-by-point and finalize submission packages cleanly.",
                    objectives = listOf(
                        "Draft calm, evidence-backed rebuttal letters addressing every concern",
                        "Verify citation hygiene, ethics disclosures, and artifact checklists"
                    ),
                    prerequisiteTitles = listOf("Writing Constructive Peer Reviews"),
                    estimatedMinutes = 40
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "research_pass1_triage",
                    title = "Pass-1 Paper Triage & 5-Bullet Card",
                    cadence = "4x/week • 20 min",
                    focusStage = "Beginner",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Read title, abstract, intro, and section headings in 7 minutes",
                        "Inspect every figure and caption closely for 8 minutes",
                        "Write a 5-bullet synthesis: problem, method, main result, gap, relevance"
                    ),
                    targetOutcome = "Fast literature triage without drowning in PDFs"
                ),
                PracticeRoutineTemplate(
                    id = "research_section_draft",
                    title = "Targeted Section & Figure Clarity Drill",
                    cadence = "3x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Outline topic sentences for 4 paragraphs before writing body prose",
                        "Draft 1 crisp paragraph or figure caption with zero vague adjectives",
                        "Cut 15% of redundant words while preserving technical precision"
                    ),
                    targetOutcome = "Tight, persuasive scientific prose and clean figures"
                ),
                PracticeRoutineTemplate(
                    id = "research_mock_review",
                    title = "Reviewer #2 Critique & Rebuttal Drill",
                    cadence = "Weekly • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Read your own draft or a recent preprint as a skeptical Reviewer #2",
                        "List the top 2 methodological or baseline objections a referee would raise",
                        "Draft concrete analytical or experimental responses for each point"
                    ),
                    targetOutcome = "Bulletproof manuscripts and persuasive peer-review rebuttals"
                )
            )
        )
    )
}
