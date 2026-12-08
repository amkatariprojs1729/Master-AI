package com.example.model

internal object CommunicationAndLifestyleSkills {

    val communicationAndCareerSkills: List<SkillTemplate> = listOf(
        SkillTemplate(
            id = "public_speaking",
            name = "Public Speaking",
            category = SkillCategory.COMMUNICATION_CAREER,
            tagline = "Vocal presence, pause control, story hooks, audience calibration, and Q&A command.",
            defaultGoal = "Deliver calm, memorable, persuasive talks to small teams or large audiences",
            searchAliases = listOf("presentation", "speech", "keynote", "stage fright"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Presence & Breath",
                    title = "Diaphragmatic Breathing & Grounded Posture",
                    summary = "Anchor feet, release shoulder tension, and slow rush nerves with steady breath before speaking.",
                    objectives = listOf(
                        "Open your first 15 seconds calmly without rushing words",
                        "Replace nervous pacing or fidgeting with grounded stance"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Presence & Breath",
                    title = "Eliminating Filler Words via Deliberate Pauses",
                    summary = "Swap 'um', 'uh', and 'like' for confident 1-second silent pauses that let points land.",
                    objectives = listOf(
                        "Deliver a 2-minute impromptu talk with fewer than 2 filler words",
                        "Use silent pauses after key sentences intentionally"
                    ),
                    prerequisiteTitles = listOf("Diaphragmatic Breathing & Grounded Posture"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Presence & Breath",
                    title = "Clean 3-Point Talk Architecture",
                    summary = "Frame talks around one clear core thesis, three memorable pillars, and a concrete close.",
                    objectives = listOf(
                        "State your talk's single big takeaway in 15 words or less",
                        "Build crisp signpost transitions between sections"
                    ),
                    prerequisiteTitles = listOf("Eliminating Filler Words via Deliberate Pauses"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Storytelling & Voice",
                    title = "Vocal Variety, Tempo & Emphasis",
                    summary = "Contrast pitch, volume, and pacing dynamically to keep listeners engaged across 10+ minutes.",
                    objectives = listOf(
                        "Slow down 20% and drop tone slightly on decisive claims",
                        "Project warmly to the back row without straining"
                    ),
                    prerequisiteTitles = listOf("Clean 3-Point Talk Architecture"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Storytelling & Voice",
                    title = "Magnetic Openings & Concrete Storytelling",
                    summary = "Open with a vivid tension, question, or micro-story rather than housekeeping apologies.",
                    objectives = listOf(
                        "Craft a 30-second story with sensory specifics and clear stakes",
                        "Connect audience pain points directly to your core message"
                    ),
                    prerequisiteTitles = listOf("Vocal Variety, Tempo & Emphasis"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Storytelling & Voice",
                    title = "Minimal Slides & Eye-Contact Loops",
                    summary = "Treat slides as visual punctuation and connect 3-5 seconds with individuals across the room.",
                    objectives = listOf(
                        "Reduce dense text slides to one visual or headline per idea",
                        "Maintain steady warmth across left, center, and right zones"
                    ),
                    prerequisiteTitles = listOf("Magnetic Openings & Concrete Storytelling"),
                    estimatedMinutes = 25
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Executive Stagecraft",
                    title = "Handling Tough Q&A & Skeptical Rooms",
                    summary = "Bridge smoothly from pointed or hostile questions back to evidence and calm clarity.",
                    objectives = listOf(
                        "Pause, validate, and answer directly in 30-45 seconds",
                        "Recover gracefully when you don't know a detail"
                    ),
                    prerequisiteTitles = listOf("Minimal Slides & Eye-Contact Loops"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Executive Stagecraft",
                    title = "Keynote Polish & Real-Time Room Reading",
                    summary = "Adapt pacing, humor, and examples on the fly based on live audience energy.",
                    objectives = listOf(
                        "Deliver a 10-minute signature talk from cue cards only",
                        "Audit video recordings for gesture congruence and energy arc"
                    ),
                    prerequisiteTitles = listOf("Handling Tough Q&A & Skeptical Rooms"),
                    estimatedMinutes = 40
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "speaking_pause_drill",
                    title = "90-Second Record & Pause Audit",
                    cadence = "Daily • 10 min",
                    focusStage = "Beginner",
                    durationMinutes = 10,
                    drillSteps = listOf(
                        "Pick a random prompt and record a 90-second voice/video explanation standing up",
                        "Count every 'um/uh/so' filler and replace each mentally with a silent breath",
                        "Re-record the same 90 seconds focusing purely on clean sentence endings"
                    ),
                    targetOutcome = "Calm vocal authority and clean filler-free phrasing"
                ),
                PracticeRoutineTemplate(
                    id = "speaking_story_loop",
                    title = "Hook + Story Variation Rep",
                    cadence = "3x/week • 20 min",
                    focusStage = "Intermediate",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Rehearse your opening 45 seconds 3 times with intentional posture and pause",
                        "Practice one 2-minute story emphasizing vocal pitch and tempo shifts",
                        "Watch playback on mute first to audit distracting hand or pacing habits"
                    ),
                    targetOutcome = "Engaging stage energy and natural expressive delivery"
                ),
                PracticeRoutineTemplate(
                    id = "speaking_qa_pressure",
                    title = "Rapid-Fire Q&A Bridging Drill",
                    cadence = "2x/week • 25 min",
                    focusStage = "Advanced",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "List 5 tough or skeptical questions an audience might challenge you with",
                        "Practice answering each in <= 40 seconds using Headline -> Proof -> Takeaway",
                        "End cleanly without trailing off or over-explaining"
                    ),
                    targetOutcome = "Unshakeable composure under live questioning"
                )
            )
        ),

        SkillTemplate(
            id = "teaching",
            name = "Teaching",
            category = SkillCategory.COMMUNICATION_CAREER,
            tagline = "Mental model scaffolding, analogies, formative checks, and adaptive coaching.",
            defaultGoal = "Explain complex ideas clearly, diagnose learner confusion quickly, and design memorable lessons",
            searchAliases = listOf("pedagogy", "mentoring", "instruction", "explaining"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Clear Explanations",
                    title = "The Curse of Knowledge & Prerequisite Mapping",
                    summary = "Break skills down to what a true beginner already knows before introducing jargon.",
                    objectives = listOf(
                        "Audit explanations to eliminate undefined insider terms",
                        "Sequence concepts from concrete intuition to formal definitions"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Clear Explanations",
                    title = "Worked Examples & Concrete-to-Abstract Arc",
                    summary = "Show one crystal-clear concrete example before generalizing into rules or formulas.",
                    objectives = listOf(
                        "Design a minimal worked example that strips away noise",
                        "Narrate expert thought processes step-by-step out loud"
                    ),
                    prerequisiteTitles = listOf("The Curse of Knowledge & Prerequisite Mapping"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Clear Explanations",
                    title = "Formative Checks Over 'Any Questions?'",
                    summary = "Verify real understanding with crisp 1-minute micro-prompts instead of passive nodding.",
                    objectives = listOf(
                        "Replace 'Does that make sense?' with open prediction questions",
                        "Encourage learners to explain concepts back in their own words"
                    ),
                    prerequisiteTitles = listOf("Worked Examples & Concrete-to-Abstract Arc"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Adaptive Coaching",
                    title = "Diagnosing Mental Model Misconceptions",
                    summary = "Listen for the exact flawed assumption behind a wrong answer rather than just re-explaining louder.",
                    objectives = listOf(
                        "Ask 'Walk me through how you arrived at that' before correcting",
                        "Craft targeted counter-examples that expose hidden misconceptions"
                    ),
                    prerequisiteTitles = listOf("Formative Checks Over 'Any Questions?'"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Adaptive Coaching",
                    title = "Socratic Questioning & Productive Struggle",
                    summary = "Give calibrated minimum hints so learners feel the 'aha!' of solving it themselves.",
                    objectives = listOf(
                        "Wait 5 full seconds after asking a probing question",
                        "Scaffold hints from conceptual nudge down to procedural clue"
                    ),
                    prerequisiteTitles = listOf("Diagnosing Mental Model Misconceptions"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Adaptive Coaching",
                    title = "Analogies, Contrasts & Boundary Cases",
                    summary = "Pair vivid analogies with explicit limits showing exactly where each metaphor stops holding.",
                    objectives = listOf(
                        "Teach every concept alongside a non-example boundary case",
                        "Tailor metaphors to the learner's background domain"
                    ),
                    prerequisiteTitles = listOf("Socratic Questioning & Productive Struggle"),
                    estimatedMinutes = 30
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Curriculum Design",
                    title = "Backward Design & Active Practice Labs",
                    summary = "Design multi-session workshops around observable outcomes and deliberate hands-on exercises.",
                    objectives = listOf(
                        "Define measurable end-of-lesson mastery criteria first",
                        "Balance 20% explanation with 80% guided active retrieval"
                    ),
                    prerequisiteTitles = listOf("Analogies, Contrasts & Boundary Cases"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Curriculum Design",
                    title = "Psychological Safety & High-Standards Feedback",
                    summary = "Critique work rigorously while keeping learners energized, curious, and confident.",
                    objectives = listOf(
                        "Separate learner identity from current work quality cleanly",
                        "Give concise next-step actionable revisions after every demo"
                    ),
                    prerequisiteTitles = listOf("Backward Design & Active Practice Labs"),
                    estimatedMinutes = 35
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "teaching_feynman_minute",
                    title = "3-Minute Jargon-Free Concept Pitch",
                    cadence = "Daily • 12 min",
                    focusStage = "Beginner",
                    durationMinutes = 12,
                    drillSteps = listOf(
                        "Pick one nuanced concept from your field",
                        "Explain it aloud in 3 minutes as if to a curious 14-year-old",
                        "Highlight every insider term that crept in and replace with a concrete example"
                    ),
                    targetOutcome = "Crystal-clear mental models without jargon bloat"
                ),
                PracticeRoutineTemplate(
                    id = "teaching_socratic_drill",
                    title = "Misconception & Socratic Hint Design",
                    cadence = "3x/week • 20 min",
                    focusStage = "Intermediate",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Write down the #1 misconception beginners hold on a target topic",
                        "Design 2 diagnostic questions that immediately reveal that misconception",
                        "Draft 2 progressive Socratic hints that guide toward insight without spoiling"
                    ),
                    targetOutcome = "Diagnostic precision and patient Socratic facilitation"
                ),
                PracticeRoutineTemplate(
                    id = "teaching_lesson_arc",
                    title = "15-Minute Active Workshop Blueprint",
                    cadence = "Weekly • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Define one concrete skill outcome learners will demonstrate by minute 15",
                        "Structure Hook (2m) -> Worked Model (4m) -> Guided Exercise (7m) -> Check (2m)",
                        "Trim slide/lecture notes by 30% to maximize learner practice time"
                    ),
                    targetOutcome = "High-retention workshops built around active mastery"
                )
            )
        ),

        SkillTemplate(
            id = "preparing_for_interviews",
            name = "Preparing for Interviews",
            category = SkillCategory.COMMUNICATION_CAREER,
            tagline = "STAR behavioral stories, structured problem-solving, calm narration, and smart questions.",
            defaultGoal = "Walk into behavioral, technical, or case interviews poised, structured, and persuasive",
            searchAliases = listOf("job interview", "star method", "behavioral", "career"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Story Bank & Basics",
                    title = "Role Decoding & Core Competency Matrix",
                    summary = "Extract the 5 real problems a hiring team needs solved from any job description.",
                    objectives = listOf(
                        "Map job requirements directly to evidence from your past work",
                        "Craft a crisp 60-second 'Tell me about yourself' narrative arc"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Story Bank & Basics",
                    title = "Building a 6-Story STAR Evidence Bank",
                    summary = "Prepare versatile Situation-Task-Action-Result stories covering conflict, failure, ownership, and impact.",
                    objectives = listOf(
                        "Keep Context <= 20% and emphasize personal Actions + measurable Results",
                        "Adapt each core story to multiple behavioral prompt angles"
                    ),
                    prerequisiteTitles = listOf("Role Decoding & Core Competency Matrix"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Story Bank & Basics",
                    title = "Clarifying Questions & Thinking Out Loud",
                    summary = "Verify constraints and scope calmly before diving into technical, case, or situational answers.",
                    objectives = listOf(
                        "Pause 5 seconds to structure thoughts before speaking",
                        "Ask 2 high-signal clarifying questions on open-ended prompts"
                    ),
                    prerequisiteTitles = listOf("Building a 6-Story STAR Evidence Bank"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Structured Execution",
                    title = "Headline-First Answering & Time Boxing",
                    summary = "Lead with a 1-sentence answer summary, then deliver 2-3 clean supporting details inside 2 minutes.",
                    objectives = listOf(
                        "Prevent rambling by checking time at the 90-second mark",
                        "Handle unexpected follow-up probes smoothly without flustering"
                    ),
                    prerequisiteTitles = listOf("Clarifying Questions & Thinking Out Loud"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Structured Execution",
                    title = "Tradeoff Analysis & Ambiguity Navigation",
                    summary = "Demonstrate senior judgment by comparing alternatives, edge cases, and practical constraints explicitly.",
                    objectives = listOf(
                        "Articulate pros, cons, and decision criteria clearly",
                        "Pivot smoothly when the interviewer changes requirements mid-question"
                    ),
                    prerequisiteTitles = listOf("Headline-First Answering & Time Boxing"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Structured Execution",
                    title = "Authentic Vulnerability on Weaknesses & Failures",
                    summary = "Share real past mistakes concisely alongside concrete system changes you built afterward.",
                    objectives = listOf(
                        "Avoid fake humble-brags in favor of genuine ownership",
                        "Demonstrate measurable growth since the failure"
                    ),
                    prerequisiteTitles = listOf("Tradeoff Analysis & Ambiguity Navigation"),
                    estimatedMinutes = 25
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Mock Simulation & Closing",
                    title = "Full Timed Mock Interview Pressure Drills",
                    summary = "Simulate real back-to-back 35-minute sessions under time limits with playback self-grading.",
                    objectives = listOf(
                        "Maintain energy and crisp clarity across multi-round simulations",
                        "Diagnose subtle verbal tics or missing quantification from recordings"
                    ),
                    prerequisiteTitles = listOf("Authentic Vulnerability on Weaknesses & Failures"),
                    estimatedMinutes = 45
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Mock Simulation & Closing",
                    title = "Reverse Interviewing & Compensation Readiness",
                    summary = "Ask insightful questions that evaluate team health and negotiate offers calmly with market benchmarks.",
                    objectives = listOf(
                        "Prepare 5 thoughtful questions tailored to interviewers' exact roles",
                        "Frame compensation and scope expectations constructively"
                    ),
                    prerequisiteTitles = listOf("Full Timed Mock Interview Pressure Drills"),
                    estimatedMinutes = 30
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "prep_interview_star_rep",
                    title = "Timed 2-Minute STAR Story Rep",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Pick 2 randomized behavioral prompts (e.g., disagreement, tight deadline)",
                        "Answer each aloud with a 2-minute timer using Headline -> STAR -> Learning",
                        "Trim background setup if Situation/Task took more than 25 seconds"
                    ),
                    targetOutcome = "Concise, high-impact stories under 2 minutes"
                ),
                PracticeRoutineTemplate(
                    id = "prep_interview_tradeoff",
                    title = "Live Think-Aloud & Ambiguity Drill",
                    cadence = "4x/week • 25 min",
                    focusStage = "Intermediate",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "Take one open-ended domain or scenario problem",
                        "Spend 3 minutes speaking clarifying questions and constraints aloud",
                        "Compare 2 competing solutions explicitly mentioning tradeoffs"
                    ),
                    targetOutcome = "Calm structured reasoning under ambiguity"
                ),
                PracticeRoutineTemplate(
                    id = "prep_interview_full_mock",
                    title = "35-Minute Simulated Round + Playback",
                    cadence = "2x/week • 40 min",
                    focusStage = "Advanced",
                    durationMinutes = 40,
                    drillSteps = listOf(
                        "Run a cold 30-minute mock session (Intro + 2 Behavioral + 1 Deep Scenario)",
                        "Review recording for posture, warmth, and quantified impact",
                        "Refine your weakest answer immediately with one crisp retry"
                    ),
                    targetOutcome = "Consistent top-tier performance on interview day"
                )
            )
        ),

        SkillTemplate(
            id = "conducting_interviews",
            name = "Conducting Interviews",
            category = SkillCategory.COMMUNICATION_CAREER,
            tagline = "Structured rubrics, bias mitigation, deep probing, candidate care, and hiring signal.",
            defaultGoal = "Run fair, high-signal, welcoming interviews that predict real job performance accurately",
            searchAliases = listOf("hiring", "interviewer", "rubric", "talent assessment"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Calibration & Rapport",
                    title = "Competency Calibration Before Questioning",
                    summary = "Align interviewers on must-have signals vs nice-to-haves before opening the interview.",
                    objectives = listOf(
                        "Map 3-4 observable behaviors directly to role success criteria",
                        "Eliminate trivia questions unrelated to daily work"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Calibration & Rapport",
                    title = "Psychological Safety & Candidate Onboarding",
                    summary = "Open the first 3 minutes warmly with agenda clarity so candidates show their true best.",
                    objectives = listOf(
                        "Set clear timing, note-taking expectations, and question format upfront",
                        "Reduce performative stress without sacrificing assessment rigor"
                    ),
                    prerequisiteTitles = listOf("Competency Calibration Before Questioning"),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Calibration & Rapport",
                    title = "Behavioral Anchors & Evidence-Only Notes",
                    summary = "Record verbatim quotes and concrete behaviors rather than gut-feel labels or personality guesses.",
                    objectives = listOf(
                        "Capture what the candidate actually said or did vs interpretations",
                        "Separate 'I' contributions from vague 'we' team narratives"
                    ),
                    prerequisiteTitles = listOf("Psychological Safety & Candidate Onboarding"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Deep Probing",
                    title = "Laddered Follow-Ups & Separating Fluff From Depth",
                    summary = "Use calm non-leading follow-up probes to uncover true ownership and decision reasoning.",
                    objectives = listOf(
                        "Ask 'What alternatives did you reject and why?' cleanly",
                        "Avoid rescuing struggling candidates too early or leading them to the answer"
                    ),
                    prerequisiteTitles = listOf("Behavioral Anchors & Evidence-Only Notes"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Deep Probing",
                    title = "Time Pacing & Respectful Redirection",
                    summary = "Keep interviews balanced across all rubric dimensions even with long-winded candidates.",
                    objectives = listOf(
                        "Redirect politely with gratitude without jarring the candidate",
                        "Reserve at least 7-10 genuine minutes for candidate Q&A"
                    ),
                    prerequisiteTitles = listOf("Laddered Follow-Ups & Separating Fluff From Depth"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Deep Probing",
                    title = "Mitigating Halo, Similarity & Anchor Biases",
                    summary = "Score each rubric dimension independently before forming an overall hire recommendation.",
                    objectives = listOf(
                        "Spot affinity bias and pedigree halo effects in self-evaluations",
                        "Challenge vague 'culture fit' phrases with concrete behavioral evidence"
                    ),
                    prerequisiteTitles = listOf("Time Pacing & Respectful Redirection"),
                    estimatedMinutes = 30
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Hiring Loops & Debriefs",
                    title = "Designing Realistic Work-Sample Assessments",
                    summary = "Replace trick puzzles with collaborative miniature work simulations calibrated for fairness.",
                    objectives = listOf(
                        "Pilot new interview prompts internally and establish scoring bars",
                        "Provide clear rubric levels from 'No Signal' to 'Strong Hire'"
                    ),
                    prerequisiteTitles = listOf("Mitigating Halo, Similarity & Anchor Biases"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Hiring Loops & Debriefs",
                    title = "Writing High-Signal Scorecards & Running Debriefs",
                    summary = "Write independent feedback within 2 hours and lead structured evidence-based hiring debriefs.",
                    objectives = listOf(
                        "Submit written independent scorecards before reading peers' notes",
                        "Weigh risk-mitigation vs growth-upside transparently in debriefs"
                    ),
                    prerequisiteTitles = listOf("Designing Realistic Work-Sample Assessments"),
                    estimatedMinutes = 30
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "interviewer_rubric_craft",
                    title = "Rubric & Behavioral Probe Design",
                    cadence = "3x/week • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Pick one role competency (e.g., ownership, debugging, cross-team alignment)",
                        "Write 1 open behavioral prompt + 3 non-leading depth probes",
                        "Define concrete Strong Signal vs Weak Signal examples in 3 lines"
                    ),
                    targetOutcome = "Consistent, fair questions tied to real job outcomes"
                ),
                PracticeRoutineTemplate(
                    id = "interviewer_notes_audit",
                    title = "Verbatim Evidence Scorecard Audit",
                    cadence = "Weekly • 20 min",
                    focusStage = "Intermediate",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Review your latest interview notes or practice transcript",
                        "Highlight subjective labels ('smart', 'confident') and replace with exact observed behaviors",
                        "Check whether every rubric category had sufficient time and probe depth"
                    ),
                    targetOutcome = "Bias-resistant scorecards backed by real evidence"
                ),
                PracticeRoutineTemplate(
                    id = "interviewer_debrief_sim",
                    title = "Mixed-Signal Debrief Synthesis",
                    cadence = "Weekly • 25 min",
                    focusStage = "Advanced",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "Take a mixed scorecard case (high craft, unclear collaboration)",
                        "Identify what concrete risk exists and whether onboarding/coaching mitigates it",
                        "Write a concise 4-sentence hire/no-hire rationale grounded strictly in rubric signals"
                    ),
                    targetOutcome = "Sharp hiring calibration and decisive debrief leadership"
                )
            )
        )
    )

    val handsOnAndLifestyleSkills: List<SkillTemplate> = listOf(
        SkillTemplate(
            id = "coding_multi_language",
            name = "Coding (Multiple Languages)",
            category = SkillCategory.HANDS_ON_LIFESTYLE,
            tagline = "Mental models, idiomatic syntax, debugging fluency, architecture, and shipping real projects.",
            defaultGoal = "Write clean, tested, idiomatic software across languages with strong debugging and design habits",
            searchAliases = listOf("programming", "python", "kotlin", "typescript", "rust", "go", "c++", "sql", "software"),
            variantLabel = "Language",
            variants = listOf("Python", "Kotlin", "TypeScript", "Rust", "Go", "C++", "SQL"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Syntax & Logic",
                    title = "Types, Variables, Control Flow & Functions",
                    summary = "Master the core building blocks, scoping rules, and function composition cleanly.",
                    objectives = listOf(
                        "Write readable conditional logic and loops without off-by-one bugs",
                        "Decompose small tasks into focused pure functions"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Syntax & Logic",
                    title = "Core Data Structures & Standard Library Idioms",
                    summary = "Choose lists, sets, maps/dictionaries, and string utilities idiomatically for clean solutions.",
                    objectives = listOf(
                        "Compare lookup vs iteration trade-offs cleanly",
                        "Use idiomatic collections transforms cleanly instead of boilerplate"
                    ),
                    prerequisiteTitles = listOf("Types, Variables, Control Flow & Functions"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Core Syntax & Logic",
                    title = "Systematic Debugging & Error Reading",
                    summary = "Read stack traces calmly, isolate minimal failing reproductions, and step through state changes.",
                    objectives = listOf(
                        "Form explicit hypotheses before changing code during debugging",
                        "Use debugger breakpoints and targeted assertions effectively"
                    ),
                    prerequisiteTitles = listOf("Core Data Structures & Standard Library Idioms"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Craft & Idioms",
                    title = "Idiomatic Language Patterns & Error Handling",
                    summary = "Adopt each language's native strengths — null-safety, ownership, async flows, or expressive types.",
                    objectives = listOf(
                        "Handle failure cases explicitly with Result/exceptions/typed errors",
                        "Avoid anti-patterns carried over blindly from other languages"
                    ),
                    prerequisiteTitles = listOf("Systematic Debugging & Error Reading"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Craft & Idioms",
                    title = "Automated Testing & Modular Boundaries",
                    summary = "Write fast unit tests covering edge cases while separating I/O cleanly from core domain logic.",
                    objectives = listOf(
                        "Cover normal, boundary, and failure inputs with clear unit tests",
                        "Refactor tight functions cleanly while keeping tests green"
                    ),
                    prerequisiteTitles = listOf("Idiomatic Language Patterns & Error Handling"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Craft & Idioms",
                    title = "Concurrency, Async Workflows & Data Persistence",
                    summary = "Manage async tasks, APIs, file/DB queries, and cancellation safely without race conditions.",
                    objectives = listOf(
                        "Structure non-blocking I/O and graceful timeout/cancellation handling",
                        "Build a small end-to-end CLI or service backed by real persistence"
                    ),
                    prerequisiteTitles = listOf("Automated Testing & Modular Boundaries"),
                    estimatedMinutes = 45
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Systems & Polyglot Fluency",
                    title = "Performance Profiling, Memory & Complexity",
                    summary = "Measure real bottlenecks with profilers rather than premature micro-optimizations.",
                    objectives = listOf(
                        "Identify O(n^2) loops, excessive allocations, and I/O chatty queries",
                        "Benchmark before and after optimizing a hot code path"
                    ),
                    prerequisiteTitles = listOf("Concurrency, Async Workflows & Data Persistence"),
                    estimatedMinutes = 45
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Systems & Polyglot Fluency",
                    title = "Cross-Language Translation & Production Design",
                    summary = "Compare paradigms across languages cleanly and ship well-documented, resilient software.",
                    objectives = listOf(
                        "Translate core architecture cleanly across two different programming languages",
                        "Conduct thoughtful code reviews focusing on clarity, invariants, and safety"
                    ),
                    prerequisiteTitles = listOf("Performance Profiling, Memory & Complexity"),
                    estimatedMinutes = 45
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "coding_kata_debug",
                    title = "20-Min Idiomatic Kata + Edge-Case Test",
                    cadence = "Daily • 20 min",
                    focusStage = "Beginner",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "Solve one small focused problem from scratch without copy-pasting",
                        "Write 3 explicit test cases including empty/boundary inputs",
                        "Refactor for readability using your target language's standard idioms"
                    ),
                    targetOutcome = "Clean syntax recall and bug-catching instincts"
                ),
                PracticeRoutineTemplate(
                    id = "coding_module_build",
                    title = "Feature Slice + Refactoring Sprint",
                    cadence = "4x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Build one self-contained feature or module with clear error handling",
                        "Separate pure business logic from I/O so tests run instantaneously",
                        "Read your own diff like a strict code reviewer and simplify one complex block"
                    ),
                    targetOutcome = "Maintainable architecture and confident test coverage"
                ),
                PracticeRoutineTemplate(
                    id = "coding_polyglot_perf",
                    title = "Cross-Language Port & Bottleneck Audit",
                    cadence = "2x/week • 40 min",
                    focusStage = "Advanced",
                    durationMinutes = 40,
                    drillSteps = listOf(
                        "Re-implement a familiar utility in a second programming language idiomatically",
                        "Profile runtime or query latency on realistic input size",
                        "Document key paradigm differences (types, concurrency, memory model)"
                    ),
                    targetOutcome = "True polyglot fluency and production-grade engineering judgment"
                )
            )
        ),

        SkillTemplate(
            id = "cooking",
            name = "Cooking",
            category = SkillCategory.HANDS_ON_LIFESTYLE,
            tagline = "Knife precision, heat control, salt-fat-acid balance, sauces, and intuitive improvisation.",
            defaultGoal = "Cook flavorful, confident meals without clinging rigidly to step-by-step recipes",
            searchAliases = listOf("culinary", "kitchen", "knife skills", "baking"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Prep & Fundamentals",
                    title = "Knife Safety, Pinch Grip & Mise en Place",
                    summary = "Use claw grip, sharp blades, and pre-prepped stations for calm, evenly sized cooking.",
                    objectives = listOf(
                        "Dice onions, carrots, and herbs consistently using a claw guide hand",
                        "Organize ingredients and tools completely before turning on heat"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Prep & Fundamentals",
                    title = "Salt, Acid, Fat & Heat Awareness",
                    summary = "Understand why tasting and layering seasoning early transforms flat dishes into restaurant-level flavor.",
                    objectives = listOf(
                        "Season ingredients at multiple stages rather than dumping salt at the end",
                        "Rescue flat sauces or soups accurately using acid (lemon, vinegar) or heat balance"
                    ),
                    prerequisiteTitles = listOf("Knife Safety, Pinch Grip & Mise en Place"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Prep & Fundamentals",
                    title = "Pan Heat, Moisture & Maillard Browning",
                    summary = "Stop steaming proteins in crowded pans by mastering preheat cues, dry surfaces, and sear timing.",
                    objectives = listOf(
                        "Test pan readiness cleanly before adding oil and ingredients",
                        "Achieve golden caramelization without burning aromatics"
                    ),
                    prerequisiteTitles = listOf("Salt, Acid, Fat & Heat Awareness"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Techniques & Sauces",
                    title = "Pan Sauces, Emulsions & Aromatics",
                    summary = "Turn browned fond into silky pan sauces, vinaigrettes, and balanced spice blooms.",
                    objectives = listOf(
                        "Deglaze, reduce, and mount a pan sauce cleanly without splitting",
                        "Build flavor foundations across mirepoix, sofrito, and toasted whole spices"
                    ),
                    prerequisiteTitles = listOf("Pan Heat, Moisture & Maillard Browning"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Techniques & Sauces",
                    title = "Multi-Component Meal Timing & Cleanliness",
                    summary = "Sequence proteins, grains, and vegetables so everything lands hot on the plate simultaneously.",
                    objectives = listOf(
                        "Work backward from serving time for a 3-component dinner",
                        "Clean prep bowls and surfaces dynamically as dishes simmer"
                    ),
                    prerequisiteTitles = listOf("Pan Sauces, Emulsions & Aromatics"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Techniques & Sauces",
                    title = "Roasting, Braising & Pasta/Grain Mastery",
                    summary = "Control carryover heat, gentle simmers, and starchy emulsions across foundational techniques.",
                    objectives = listOf(
                        "Judge protein and roast vegetable doneness by touch, aroma, and temp",
                        "Emulsify silky pasta sauces cleanly using pasta cooking water"
                    ),
                    prerequisiteTitles = listOf("Multi-Component Meal Timing & Cleanliness"),
                    estimatedMinutes = 40
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Culinary Intuition",
                    title = "Improvising Pantry Meals Without Recipes",
                    summary = "Cook confidently from whatever produce and pantry staples are in season using flavor ratios.",
                    objectives = listOf(
                        "Substitute ingredients cleanly based on function (fat, acid, umami, texture)",
                        "Balance crunch, creaminess, brightness, and warmth intentionally"
                    ),
                    prerequisiteTitles = listOf("Roasting, Braising & Pasta/Grain Mastery"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Culinary Intuition",
                    title = "Hosting Multi-Course Menus Calmly",
                    summary = "Prep make-ahead components and plate composed dishes smoothly for guests without kitchen chaos.",
                    objectives = listOf(
                        "Design a 3-course menu prioritizing make-ahead sauces and cold/warm contrast",
                        "Execute final assembly in under 20 minutes while hosting"
                    ),
                    prerequisiteTitles = listOf("Improvising Pantry Meals Without Recipes"),
                    estimatedMinutes = 45
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "cooking_knife_taste",
                    title = "Uniform Dice & Seasoning Calibration",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "Prep one aromatic (onion or vegetable) focusing strictly on even-sized cuts",
                        "Taste a small portion before salting, after salting, and after 3 drops of citrus/vinegar",
                        "Note how each adjustment changed brightness and aroma"
                    ),
                    targetOutcome = "Faster knife rhythm and reliable palate calibration"
                ),
                PracticeRoutineTemplate(
                    id = "cooking_sear_sauce",
                    title = "Sear + Pan Sauce Technique Session",
                    cadence = "3x/week • 30 min",
                    focusStage = "Intermediate",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Complete full mise en place and pat protein/veggies bone-dry before cooking",
                        "Sear undisturbed until golden brown develops on the pan bottom",
                        "Deglaze with broth/water/citrus, reduce by half, and finish with butter/olive oil + herbs"
                    ),
                    targetOutcome = "Crisp browning and glossy restaurant-style pan sauces"
                ),
                PracticeRoutineTemplate(
                    id = "cooking_pantry_improv",
                    title = "Zero-Recipe Pantry Challenge",
                    cadence = "Weekly • 35 min",
                    focusStage = "Advanced",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "Pick 4 available ingredients and select one technique (roast, stir-fry, braise, bowl)",
                        "Plan flavor profile explicitly: base aromatic + main + acid + crunchy garnish",
                        "Cook cleanly and note one ratio improvement for next time"
                    ),
                    targetOutcome = "True recipe-free kitchen confidence and flavor intuition"
                )
            )
        ),

        SkillTemplate(
            id = "yoga",
            name = "Yoga",
            category = SkillCategory.HANDS_ON_LIFESTYLE,
            tagline = "Breath-led movement, joint stability, foundational asanas, balance, and mindful recovery.",
            defaultGoal = "Build mobility, core stability, breath awareness, and a sustainable injury-free daily yoga practice",
            searchAliases = listOf("vinyasa", "hatha", "mobility", "breathwork", "pranayama"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Breath & Alignment",
                    title = "Nasal Breath (Ujjayi) & Spine Neutrality",
                    summary = "Synchronize smooth nasal inhales/exhales with gentle cat-cow and neutral spinal alignment.",
                    objectives = listOf(
                        "Maintain calm, unforced nasal breathing throughout gentle movement",
                        "Distinguish hip hinging from rounding the lower back"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Breath & Alignment",
                    title = "Foundational Standing & Sun Salutation Shapes",
                    summary = "Move mindfully through Mountain, Forward Fold, Plank/Knees-Down, Cobra, and Downward Dog.",
                    objectives = listOf(
                        "Modify poses cleanly with bent knees or blocks without wrist/back strain",
                        "Flow smoothly through 3 cycles of Sun Salutation A with breath cues"
                    ),
                    prerequisiteTitles = listOf("Nasal Breath (Ujjayi) & Spine Neutrality"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Breath & Alignment",
                    title = "Warrior Alignment & Restorative Wind-Down",
                    summary = "Establish steady leg strength in Warrior I/II and calm the nervous system in Savasana.",
                    objectives = listOf(
                        "Stack front knee safely over ankle with engaged back leg",
                        "Hold 3 minutes of quiet breath observation in Savasana"
                    ),
                    prerequisiteTitles = listOf("Foundational Standing & Sun Salutation Shapes"),
                    estimatedMinutes = 25
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Strength & Balance",
                    title = "Core Engagement & Standing Balances",
                    summary = "Use drishti gaze and subtle core bracing to hold Tree, Warrior III, and Half Moon smoothly.",
                    objectives = listOf(
                        "Hold standing single-leg balances steadily for 5 slow breaths per side",
                        "Transition calmly between balances without collapsing breath rhythm"
                    ),
                    prerequisiteTitles = listOf("Warrior Alignment & Restorative Wind-Down"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Strength & Balance",
                    title = "Hip Mobility, Twists & Shoulder Opening",
                    summary = "Explore safe external/internal hip rotation, thoracic twists, and shoulder stabilization.",
                    objectives = listOf(
                        "Lengthen spine on inhales before deepening gentle seated or lunging twists",
                        "Keep shoulders broad away from ears during plank and downward dog"
                    ),
                    prerequisiteTitles = listOf("Core Engagement & Standing Balances"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Strength & Balance",
                    title = "Chaturanga Mechanics & Fluid Vinyasa Linking",
                    summary = "Build eccentric tricep and scapular control so transitions protect shoulders long-term.",
                    objectives = listOf(
                        "Lower smoothly with elbows hugging ribs without shoulder dip",
                        "Flow continuously through a balanced 25-minute vinyasa sequence"
                    ),
                    prerequisiteTitles = listOf("Hip Mobility, Twists & Shoulder Opening"),
                    estimatedMinutes = 35
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Self-Practice & Subtle Craft",
                    title = "Pranayama Ratios & Deep Focus",
                    summary = "Practice box breathing, alternate-nostril balance (Nadi Shodhana), and seated stillness.",
                    objectives = listOf(
                        "Complete 8 calm rounds of Nadi Shodhana without air hunger",
                        "Maintain composed focus during demanding isometric holds"
                    ),
                    prerequisiteTitles = listOf("Chaturanga Mechanics & Fluid Vinyasa Linking"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Self-Practice & Subtle Craft",
                    title = "Self-Guided Sequencing & Peak Pose Prep",
                    summary = "Design safe personal flows tailored to daily energy, warming target joints cleanly toward peak shapes.",
                    objectives = listOf(
                        "Sequence warmup -> mobilization -> peak -> counterpose -> cooldown logically",
                        "Adjust intensity intuitively to honor recovery vs strength days"
                    ),
                    prerequisiteTitles = listOf("Pranayama Ratios & Deep Focus"),
                    estimatedMinutes = 35
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "yoga_morning_flow",
                    title = "15-Min Spine, Breath & Sun Flow",
                    cadence = "Daily • 15 min",
                    focusStage = "Beginner",
                    durationMinutes = 15,
                    drillSteps = listOf(
                        "2 min: Seated nasal breathing + slow neck/shoulder rolls",
                        "8 min: Cat-cow, 3 slow modified Sun Salutations, and gentle Warrior II holds",
                        "5 min: Supine twist + 3 minutes unhurried Savasana rest"
                    ),
                    targetOutcome = "Daily joint lubrication, better posture, and calmer nervous system"
                ),
                PracticeRoutineTemplate(
                    id = "yoga_balance_mobility",
                    title = "25-Min Core, Hip & Balance Sequence",
                    cadence = "4x/week • 25 min",
                    focusStage = "Intermediate",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "5 min: Wrist prep, cat-cow, and plank-to-down-dog scapular presses",
                        "12 min: Low lunge twists, Warrior II -> Side Angle, and 5-breath Tree/Warrior III",
                        "8 min: Pigeon or figure-4 hip release + slow supine bridge and breath reset"
                    ),
                    targetOutcome = "Greater hip mobility, steady balance, and shoulder resilience"
                ),
                PracticeRoutineTemplate(
                    id = "yoga_pranayama_self",
                    title = "Self-Guided Flow + Pranayama Sit",
                    cadence = "3x/week • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "18 min: Intuitive breath-led flow targeting one mobility or arm-balance prep area",
                        "6 min: Gentle counterposes (gentle backbend -> twist -> forward fold)",
                        "6 min: Alternate-nostril breathing (Nadi Shodhana) into quiet seated stillness"
                    ),
                    targetOutcome = "Deep mind-breath integration and sustainable self-practice"
                )
            )
        ),

        SkillTemplate(
            id = "sports",
            name = "Sports",
            category = SkillCategory.HANDS_ON_LIFESTYLE,
            tagline = "Athletic movement mechanics, footwork, game IQ, conditioning, and injury-smart recovery.",
            defaultGoal = "Develop explosive clean technique, endurance, tactical awareness, and consistent match play",
            searchAliases = listOf("athletics", "running", "tennis", "basketball", "swimming", "fitness", "strength"),
            variantLabel = "Sport",
            variants = listOf("Running", "Tennis", "Basketball", "Swimming", "Strength & Conditioning"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Movement Foundations",
                    title = "Dynamic Warmup, Posture & Footwork Balance",
                    summary = "Prepare joints cleanly and master athletic ready stance, weight distribution, and deceleration.",
                    objectives = listOf(
                        "Run a 7-minute dynamic mobility warmup before intense movement",
                        "Maintain balanced athletic base during starts, stops, and direction changes"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Movement Foundations",
                    title = "Fundamental Skill Mechanics at Controlled Speed",
                    summary = "Groove clean core technique slowly before adding game speed or fatigue.",
                    objectives = listOf(
                        "Perform core sport movements cleanly with repeatable alignment",
                        "Avoid rushing form when practicing unfamiliar drills"
                    ),
                    prerequisiteTitles = listOf("Dynamic Warmup, Posture & Footwork Balance"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Movement Foundations",
                    title = "Aerobic Base & Effort Pacing",
                    summary = "Build cardiovascular durability gradually using conversational Zone-2 sessions without burnout.",
                    objectives = listOf(
                        "Complete 20-30 minutes of steady rhythmic effort comfortably",
                        "Distinguish healthy effort fatigue from sharp joint warning pain"
                    ),
                    prerequisiteTitles = listOf("Fundamental Skill Mechanics at Controlled Speed"),
                    estimatedMinutes = 30
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Speed & Tactics",
                    title = "Agility, Rhythm & Reactive Footwork",
                    summary = "Link crisp split-steps, transitions, or pacing shifts seamlessly to live cues.",
                    objectives = listOf(
                        "React smoothly to visual/audio cues without losing balance",
                        "Maintain clean technique at 75-85% competitive speed"
                    ),
                    prerequisiteTitles = listOf("Aerobic Base & Effort Pacing"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Speed & Tactics",
                    title = "Sport-Specific Conditioning & Interval Control",
                    summary = "Alternate high-output efforts with active recovery matching real match demands.",
                    objectives = listOf(
                        "Recover heart rate and breathing efficiently between bursts",
                        "Sustain late-session form accuracy when mildly fatigued"
                    ),
                    prerequisiteTitles = listOf("Agility, Rhythm & Reactive Footwork"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Speed & Tactics",
                    title = "Positional IQ & High-Percentage Decisions",
                    summary = "Choose high-percentage plays, angles, and spacing instead of low-odds hero moves.",
                    objectives = listOf(
                        "Analyze one recurring tactical mistake from recent sessions",
                        "Make smart, low-error selections under moderate pressure"
                    ),
                    prerequisiteTitles = listOf("Sport-Specific Conditioning & Interval Control"),
                    estimatedMinutes = 30
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Peak Performance",
                    title = "Pressure Simulation & Competitive Composure",
                    summary = "Practice clutch scenarios with score pressure and steady pre-point reset routines.",
                    objectives = listOf(
                        "Use a 5-second breath + cue reset after any unforced error",
                        "Execute signature patterns reliably in clutch moments"
                    ),
                    prerequisiteTitles = listOf("Positional IQ & High-Percentage Decisions"),
                    estimatedMinutes = 40
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Peak Performance",
                    title = "Periodized Training, Mobility & Recovery",
                    summary = "Balance hard training days with deload weeks, sleep, and targeted strength maintenance.",
                    objectives = listOf(
                        "Track weekly training load and soreness to prevent overuse setbacks",
                        "Combine mobility cooldowns with consistent hydration/recovery"
                    ),
                    prerequisiteTitles = listOf("Pressure Simulation & Competitive Composure"),
                    estimatedMinutes = 35
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "sports_form_footwork",
                    title = "Warmup, Footwork & Clean Form Block",
                    cadence = "Daily / 5x week • 20 min",
                    focusStage = "Beginner",
                    durationMinutes = 20,
                    drillSteps = listOf(
                        "5 min: Joint mobility + dynamic leg swings, skips, and shoulder openers",
                        "10 min: Slow, ultra-clean core technique reps focusing on balance",
                        "5 min: Easy cooldown walk/stretch + hydration check"
                    ),
                    targetOutcome = "Smooth injury-smart movement patterns and steady rhythm"
                ),
                PracticeRoutineTemplate(
                    id = "sports_interval_tactics",
                    title = "Speed Transition & Conditioning Circuit",
                    cadence = "3x/week • 35 min",
                    focusStage = "Intermediate",
                    durationMinutes = 35,
                    drillSteps = listOf(
                        "7 min: Dynamic warmup building gradually to 75% pace",
                        "20 min: Alternating sharp technique/tactical reps with 45s controlled rest",
                        "8 min: Cooldown + log one tactical win and one form correction"
                    ),
                    targetOutcome = "Faster transition speed and late-game stamina"
                ),
                PracticeRoutineTemplate(
                    id = "sports_pressure_scrimmage",
                    title = "Clutch Scenario + Recovery Audit",
                    cadence = "2x/week • 40 min",
                    focusStage = "Advanced",
                    durationMinutes = 40,
                    drillSteps = listOf(
                        "Run competitive constrained drills (e.g., must score/execute 3 clean sequences in a row)",
                        "Practice your 5-second between-rep breath reset after every error",
                        "Finish with 10 minutes targeted mobility for primary workload joints"
                    ),
                    targetOutcome = "Calm execution under fatigue and peak match readiness"
                )
            )
        ),

        SkillTemplate(
            id = "gardening",
            name = "Gardening",
            category = SkillCategory.HANDS_ON_LIFESTYLE,
            tagline = "Living soil health, sunlight/water rhythms, propagation, companion planting, and seasonal harvests.",
            defaultGoal = "Grow thriving edible herbs, vegetables, and ornamentals sustainably across seasons",
            searchAliases = listOf("plants", "soil", "compost", "herbs", "vegetables", "horticulture"),
            beginnerMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Soil, Light & Water",
                    title = "Sun Mapping, Microclimates & Plant Selection",
                    summary = "Observe morning vs afternoon light hours and choose hardy beginner crops matched to your space.",
                    objectives = listOf(
                        "Measure direct sun hours across your balcony, patio, or yard beds",
                        "Match full-sun vs partial-shade plants accurately to spots"
                    ),
                    prerequisiteTitles = emptyList(),
                    estimatedMinutes = 20
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Soil, Light & Water",
                    title = "Soil Structure, Drainage & Organic Compost",
                    summary = "Build airy, moisture-retentive living soil instead of compacted dirt so roots thrive.",
                    objectives = listOf(
                        "Mix or amend beds/pots with compost and proper drainage aeration",
                        "Perform a simple jar/squeeze texture check on your soil"
                    ),
                    prerequisiteTitles = listOf("Sun Mapping, Microclimates & Plant Selection"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Beginner Milestones • Soil, Light & Water",
                    title = "Deep Watering Habits & Mulch Conservation",
                    summary = "Water roots deeply rather than shallow daily sprinkles, and lock moisture in with organic mulch.",
                    objectives = listOf(
                        "Use the 2-inch finger moisture test before watering containers or beds",
                        "Mulch around stems cleanly without burying plant crowns"
                    ),
                    prerequisiteTitles = listOf("Soil Structure, Drainage & Organic Compost"),
                    estimatedMinutes = 20
                )
            ),
            intermediateMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Growth & Protection",
                    title = "Seed Starting, Hardening Off & Cuttings",
                    summary = "Propagate new plants cleanly from seeds or stem cuttings without leggy stretching or transplant shock.",
                    objectives = listOf(
                        "Adjust light distance and airflow to grow sturdy stocky seedlings",
                        "Harden off indoor starts smoothly over 7 days before planting out"
                    ),
                    prerequisiteTitles = listOf("Deep Watering Habits & Mulch Conservation"),
                    estimatedMinutes = 30
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Growth & Protection",
                    title = "Pruning, Pinching & Trellis Training",
                    summary = "Direct plant energy into bushier herbs, healthier airflow, and heavy fruit set with clean snips.",
                    objectives = listOf(
                        "Pinch basil/herbs above leaf nodes to double branching",
                        "Prune lower leaves and suckers cleanly for fungal prevention"
                    ),
                    prerequisiteTitles = listOf("Seed Starting, Hardening Off & Cuttings"),
                    estimatedMinutes = 25
                ),
                GeneratedTopicSpec(
                    chapterIndex = 1,
                    chapterTitle = "Intermediate Milestones • Growth & Protection",
                    title = "Integrated Pest Management & Pollinator Care",
                    summary = "Spot aphids, powdery mildew, and nutrient cues early using ecological controls first.",
                    objectives = listOf(
                        "Inspect leaf undersides weekly to catch pests before outbreaks",
                        "Invite ladybugs, bees, and hoverflies with companion flowers"
                    ),
                    prerequisiteTitles = listOf("Pruning, Pinching & Trellis Training"),
                    estimatedMinutes = 30
                )
            ),
            advancedMilestones = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Regenerative Yield",
                    title = "Succession Planting & Crop Rotation",
                    summary = "Stagger sowings every 2-3 weeks and rotate plant families to maximize continuous harvests.",
                    objectives = listOf(
                        "Plan warm-to-cool season relays so beds stay productive",
                        "Rotate heavy feeders, legumes, and root crops cleanly"
                    ),
                    prerequisiteTitles = listOf("Integrated Pest Management & Pollinator Care"),
                    estimatedMinutes = 35
                ),
                GeneratedTopicSpec(
                    chapterIndex = 2,
                    chapterTitle = "Advanced Milestones • Regenerative Yield",
                    title = "Composting Mastery & Garden Journal Insights",
                    summary = "Balance carbon/nitrogen compost piles and refine your local frost-to-harvest calendar.",
                    objectives = listOf(
                        "Diagnose compost moisture, aeration, and brown-to-green balance",
                        "Track germination dates, yields, and microclimate observations year-over-year"
                    ),
                    prerequisiteTitles = listOf("Succession Planting & Crop Rotation"),
                    estimatedMinutes = 30
                )
            ),
            practiceRoutines = listOf(
                PracticeRoutineTemplate(
                    id = "garden_morning_walk",
                    title = "Daily 10-Min Soil, Moisture & Leaf Walk",
                    cadence = "Daily • 10 min",
                    focusStage = "Beginner",
                    durationMinutes = 10,
                    drillSteps = listOf(
                        "Check top 2 inches of soil moisture by hand before reaching for the watering can",
                        "Flip 3-4 older leaves to scan early for aphids, slugs, or mildew spots",
                        "Remove any yellowing lower leaves cleanly and log one quick observation"
                    ),
                    targetOutcome = "Consistent watering intuition and early issue detection"
                ),
                PracticeRoutineTemplate(
                    id = "garden_prune_feed",
                    title = "Pruning, Pinching & Compost Care Session",
                    cadence = "2x/week • 25 min",
                    focusStage = "Intermediate",
                    durationMinutes = 25,
                    drillSteps = listOf(
                        "Sanitize shears and pinch herb/fruiting shoots above healthy nodes",
                        "Tie or guide climbing stems gently along stakes or trellises",
                        "Top-dress stressed containers with compost and check mulch coverage"
                    ),
                    targetOutcome = "Bushier healthy growth, cleaner airflow, and bigger harvests"
                ),
                PracticeRoutineTemplate(
                    id = "garden_succession_plan",
                    title = "Succession Sowing & Soil Audit Block",
                    cadence = "Weekly • 30 min",
                    focusStage = "Advanced",
                    durationMinutes = 30,
                    drillSteps = listOf(
                        "Harvest mature produce early to encourage continuous fruiting",
                        "Sow one succession tray or label upcoming replacement seedlings",
                        "Aerate compost pile and update your seasonal planting/yield log"
                    ),
                    targetOutcome = "Continuous multi-season harvests and thriving living soil"
                )
            )
        )
    )
}
