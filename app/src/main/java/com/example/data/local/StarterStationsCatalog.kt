package com.example.data.local

import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationEntity

data class SeedStationBundle(
    val station: StationEntity,
    val concepts: List<StationConceptEntity>
)

object StarterStationsCatalog {

    fun starterStations(): List<SeedStationBundle> = listOf(
        // 1. Emergency (Level 1) — Paediatric Anaphylaxis / Acute Emergency
        SeedStationBundle(
            station = StationEntity(
                caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                title = "Acute Paediatric Anaphylaxis",
                stationType = "Emergency",
                level = 1,
                topicGroup = "Paediatric Emergencies",
                stem = "You are the FY2 in ED. A 6-year-old boy (20 kg) develops sudden stridor, generalised urticaria, lip swelling, and wheeze 10 minutes after eating a peanut biscuit. BP 78/45, HR 148, SpO2 89% on air.",
                candidateInstructions = "Outline your immediate assessment, life-saving treatment with doses, and escalation/monitoring plan.",
                timeLimitMin = 5,
                modelAnswer = "Assess: Call for senior help early. Rapid ABCDE assessment — check airway patency for stridor/oedema, breathing work/SpO2, circulation cap refill/BP, disability/glucose, exposure for rash while removing trigger.\n" +
                    "Act: Lay flat with legs raised (or sit up if severe respiratory distress). Give IM Adrenaline 1:1000 150 mcg (0.15 mL) into anterolateral thigh immediately; repeat every 5 minutes if needed. High-flow 100% O2 via non-rebreather mask. Gain IV/IO access and give 20 mL/kg 0.9% NaCl crystalloid bolus. Nebulised salbutamol if persistent bronchospasm. Avoid delayed IV antihistamines/steroids ahead of adrenaline.\n" +
                    "Escalate/Explain: Escalate to senior paediatrics/anaesthetics early for potential difficult airway. Monitor ECG, SpO2, BP; observe 6–12 hours for biphasic reaction; check serum tryptase within 1–2h; prescribe adrenaline auto-injector and allergy follow-up.",
                source = "Resus Council UK Anaphylaxis Guidelines",
                verified = true,
                twistText = "Repeat IM adrenaline given at 5 mins: stridor persists and child is becoming drowsy (RR 10). State immediate airway & IV action.",
                twistTimeSec = 150,
                guidedHint = "Think ABCDE, immediate IM adrenaline weight dose, positioning, 100% O2, fluid bolus, tryptase & biphasic observation."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                    conceptId = "C1_ABCDE",
                    seq = 1,
                    section = "Assess",
                    concept = "ABCDE assessment & remove trigger",
                    synonyms = "abcde|abc|airway breathing circulation|check airway|stridor|remove allergen",
                    critical = true,
                    negationProne = true,
                    value = "Airway/Stridor first",
                    whyItMatters = "Rapidly identifies life-threatening upper airway oedema or shock before collapse.",
                    commonMistake = "Focusing on rash alone without structured ABCDE and checking airway patency.",
                    alternatives = "Targeted primary survey assessing airway, work of breathing, perfusion"
                ),
                StationConceptEntity(
                    caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                    conceptId = "C2_IM_ADRENALINE",
                    seq = 2,
                    section = "Act",
                    concept = "IM Adrenaline anterolateral thigh",
                    synonyms = "adrenaline|epinephrine|im adrenaline|intramuscular adrenaline|1:1000|epipen",
                    critical = true,
                    negationProne = true,
                    value = "150 mcg (0.15 mL of 1:1000) IM",
                    whyItMatters = "First-line alpha/beta agonist reversing laryngeal oedema, bronchospasm, and vasodilatory shock.",
                    commonMistake = "Giving antihistamine or hydrocortisone first, or using IV bolus adrenaline without arrest/infusion.",
                    alternatives = "Repeat IM 150 mcg after 5 minutes if no improvement",
                    linkedNodeId = "cardiology_tamponade_shock"
                ),
                StationConceptEntity(
                    caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                    conceptId = "C3_OXYGEN_POSITION",
                    seq = 3,
                    section = "Act",
                    concept = "High-flow oxygen & safe positioning",
                    synonyms = "oxygen|high flow o2|non rebreather|15l o2|lie flat|legs raised|elevate legs",
                    critical = false,
                    negationProne = true,
                    value = "15 L/min 100% O2 via NRB",
                    whyItMatters = "Corrects hypoxaemia and preserves venous return (avoid standing patient up).",
                    commonMistake = "Allowing hypotensive patient to sit upright or stand suddenly.",
                    alternatives = "Semi-recumbent only if severe respiratory distress"
                ),
                StationConceptEntity(
                    caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                    conceptId = "C4_FLUID_BOLUS",
                    seq = 4,
                    section = "Act",
                    concept = "IV crystalloid fluid challenge",
                    synonyms = "iv access|fluid bolus|saline|nacl|crystalloid|hartmann|20ml/kg|20 ml/kg",
                    critical = false,
                    negationProne = true,
                    value = "20 mL/kg 0.9% NaCl (400 mL)",
                    whyItMatters = "Restores intravascular volume depleted by capillary leak and vasodilation.",
                    commonMistake = "Using adult 500 mL fixed bolus without weight calculation in paediatrics.",
                    alternatives = "10 mL/kg repeated boluses with reassessment"
                ),
                StationConceptEntity(
                    caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                    conceptId = "C5_GLUCOSE_SEIZURE_SAFETY",
                    seq = 5,
                    section = "Assess",
                    concept = "Check blood glucose",
                    synonyms = "glucose|bm|capillary glucose|blood sugar|hypoglycaemia|hypoglycemia",
                    critical = true,
                    negationProne = true,
                    value = "Target >= 4.0 mmol/L",
                    whyItMatters = "Rule out hypoglycaemia in any acutely drowsy or shocked child.",
                    commonMistake = "Assuming drowsiness is purely post-ictal or hypoxic without checking BM."
                ),
                StationConceptEntity(
                    caseId = "EMERG_PAEDS_ANAPHYLAXIS_01",
                    conceptId = "C6_ESCALATE_TRYPTASE",
                    seq = 6,
                    section = "Escalate/Explain",
                    concept = "Senior anaesthetic escalation, tryptase & biphasic observation",
                    synonyms = "escalate|senior|anaesthetics|icu|picu|tryptase|biphasic|observe|auto-injector",
                    critical = false,
                    negationProne = false,
                    value = "Observe 6-12h; tryptase < 2h",
                    whyItMatters = "Stridor risks imminent airway loss; up to 20% can have delayed biphasic reactions.",
                    commonMistake = "Discharging immediately once symptoms resolve without tryptase or safety-netting.",
                    alternatives = "Call resuscitation/ENT team alongside anaesthetics"
                )
            )
        ),

        // 2. Emergency (Level 3 — Sibling Cardiology/Shock variant for topic rotation)
        SeedStationBundle(
            station = StationEntity(
                caseId = "EMERG_CARDIO_TAMPONADE_01",
                title = "Post-PCI Hypotension & Cardiac Tamponade",
                stationType = "Emergency",
                level = 3,
                topicGroup = "Acute Cardiology",
                stem = "A 68-year-old man becomes acutely hypotensive (BP 76/52, HR 128, SpO2 94%) 45 minutes after complex coronary angioplasty. He is clammy with distended neck veins, clear lung fields, and pulsus paradoxus.",
                candidateInstructions = "Outline immediate bedside assessment, urgent stabilization & definitive intervention, and escalation.",
                timeLimitMin = 5,
                modelAnswer = "Assess: Rapid ABCDE, identify Beck's triad (hypotension, elevated JVP, muffled heart sounds) and clear lungs pointing to obstructive shock / pericardial tamponade. Immediate bedside echocardiogram (avoid delaying if peri-arrest) and 12-lead ECG.\n" +
                    "Act: High-flow oxygen, wide-bore IV access, cautious small crystalloid fluid bolus (250–500 mL) while preparing definitive drainage; avoid nitrates/diuretics which drop preload. Urgent needle pericardiocentesis under echo/fluoroscopic guidance with aspiration.\n" +
                    "Escalate/Explain: Alert on-call cardiology / cath lab team & cardiothoracic surgery immediately, explain acute procedure and complication to patient/family, continuous haemodynamic monitoring.",
                source = "ESC Pericardial Disease Guidelines",
                verified = true,
                twistText = "Repeat BP drops to 58/36 and rhythm strips show electrical alternans with worsening confusion.",
                twistTimeSec = 140,
                guidedHint = "Think Beck's triad, bedside echo, careful preload support (no vasodilators), urgent pericardiocentesis, cath lab escalation."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "EMERG_CARDIO_TAMPONADE_01",
                    conceptId = "T1_RECOGNIZE_BECK",
                    seq = 1,
                    section = "Assess",
                    concept = "Recognise obstructive shock & Beck's triad",
                    synonyms = "beck triad|beck's triad|tamponade|pericardial tamponade|obstructive shock|raised jvp|muffled heart sounds|pulsus paradoxus",
                    critical = true,
                    negationProne = true,
                    value = "Hypotension + high JVP + muffled sounds",
                    whyItMatters = "Distinguishes tamponade from cardiogenic pulmonary oedema where lungs are wet.",
                    commonMistake = "Treating as LV failure with furosemide or GTN, precipitating arrest.",
                    linkedNodeId = "Which of the following features are characteristic findings of cardiac tamponade"
                ),
                StationConceptEntity(
                    caseId = "EMERG_CARDIO_TAMPONADE_01",
                    conceptId = "T2_BEDSIDE_ECHO",
                    seq = 2,
                    section = "Assess",
                    concept = "Urgent bedside echocardiogram & ECG",
                    synonyms = "echo|echocardiogram|bedside echo|pocus|ultrasound|ecg|electrical alternans",
                    critical = false,
                    negationProne = true,
                    value = "Confirm effusion / RV collapse",
                    whyItMatters = "Confirms pericardial fluid and right ventricular diastolic collapse within seconds.",
                    commonMistake = "Waiting for CT chest instead of bedside POCUS."
                ),
                StationConceptEntity(
                    caseId = "EMERG_CARDIO_TAMPONADE_01",
                    conceptId = "T3_PRELOAD_AVOID_DIURETICS",
                    seq = 3,
                    section = "Act",
                    concept = "Cautious IV fluid bolus & avoid vasodilators/diuretics",
                    synonyms = "fluid bolus|saline|crystalloid|preload|avoid diuretics|avoid furosemide|avoid nitrates|hold heparin",
                    critical = false,
                    negationProne = true,
                    value = "250-500 mL IV fluid",
                    whyItMatters = "Maintains ventricular filling pressure against high intrapericardial pressure.",
                    commonMistake = "Giving aggressive diuretics or GTN to a breathless hypotensive patient."
                ),
                StationConceptEntity(
                    caseId = "EMERG_CARDIO_TAMPONADE_01",
                    conceptId = "T4_PERICARDIOCENTESIS",
                    seq = 4,
                    section = "Act",
                    concept = "Urgent pericardiocentesis",
                    synonyms = "pericardiocentesis|drain effusion|pericardial drain|needle aspiration|needle drainage",
                    critical = true,
                    negationProne = true,
                    value = "Subxiphoid / echo-guided drainage",
                    whyItMatters = "Even aspirating 50-100 mL immediately restores cardiac output.",
                    commonMistake = "Attempting conservative medical management in unstable post-PCI tamponade.",
                    alternatives = "Urgent surgical pericardial window if clotted haemopericardium"
                ),
                StationConceptEntity(
                    caseId = "EMERG_CARDIO_TAMPONADE_01",
                    conceptId = "T5_CATHLAB_ESCALATE",
                    seq = 5,
                    section = "Escalate/Explain",
                    concept = "Immediate cardiology/cath lab & surgical escalation",
                    synonyms = "escalate|cardiologist|cath lab|cardiothoracic|senior|consent|explain",
                    critical = false,
                    negationProne = false,
                    value = "Immediate consultant alert",
                    whyItMatters = "Post-PCI coronary perforation may require covered stent or surgical repair.",
                    commonMistake = "Failing to notify the interventional operator promptly."
                )
            )
        ),

        // 3. History (Level 2) — Acute Chest Pain / Aortic Stenosis / ACS History
        SeedStationBundle(
            station = StationEntity(
                caseId = "HIST_CARDIO_CHESTPAIN_01",
                title = "Exertional Chest Pain & Syncope History",
                stationType = "History",
                level = 2,
                topicGroup = "Acute Cardiology",
                stem = "Mr Patel, 66, presents to clinic after fainting while climbing stairs and experiencing central tight chest discomfort over the last 3 months.",
                candidateInstructions = "List the focused history questions you must ask, your top differentials, and your initial diagnostic plan.",
                timeLimitMin = 5,
                modelAnswer = "History: Characterise chest pain via SOCRATES (site, onset, radiation to jaw/arms, exertion trigger, GTN response). Clarify syncope (prodrome, exertional timing, palpitations, head injury, witnesses). Screen red flags (tearing interscapular pain, haemoptysis, unilateral leg swelling, fever) and cardiovascular risk factors, medications, family history of sudden cardiac death.\n" +
                    "Differentials: Severe aortic stenosis (classic triad: angina, exertional syncope, dyspnoea), acute coronary syndrome / stable angina, hypertrophic cardiomyopathy, arrhythmia (VT/complete heart block), pulmonary embolism.\n" +
                    "Plan: Examine vitals and precordium (slow-rising pulse, narrow pulse pressure, ESM radiating to carotids), urgent 12-lead ECG, troponin/FBC/UEs, transthoracic echocardiogram, safety-net on avoiding strenuous exertion and driving (DVLA rules) until evaluated.",
                source = "NICE Chest Pain / Valvular Disease",
                verified = true,
                guidedHint = "Cover SOCRATES, syncope timeline (before/during/after), AS triad, ACS vs AS vs PE vs HOCM, ECG/echo & driving advice."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "HIST_CARDIO_CHESTPAIN_01",
                    conceptId = "H1_SOCRATES",
                    seq = 1,
                    section = "History",
                    concept = "Pain character & exertion/relieving factors (SOCRATES)",
                    synonyms = "socrates|character|radiation|exertion|relieving|gtn|duration",
                    critical = false,
                    negationProne = true,
                    value = "Exertional central tightness",
                    whyItMatters = "Distinguishes ischaemic/demand angina from pleuritic or aortic dissection pain."
                ),
                StationConceptEntity(
                    caseId = "HIST_CARDIO_CHESTPAIN_01",
                    conceptId = "H2_SYNCOPE_DETAIL",
                    seq = 2,
                    section = "History",
                    concept = "Syncope timing (during exertion) & red flags",
                    synonyms = "syncope|faint|blackout|prodrome|palpitations|witness|tongue biting|collapse",
                    critical = true,
                    negationProne = true,
                    value = "Exertional syncope = structural/arrhythmic",
                    whyItMatters = "Syncope occurring DURING exertion strongly signals fixed outflow obstruction or malignant arrhythmia.",
                    commonMistake = "Concluding vasovagal syncope without asking whether collapse happened mid-effort."
                ),
                StationConceptEntity(
                    caseId = "HIST_CARDIO_CHESTPAIN_01",
                    conceptId = "H3_CARDIO_RISK",
                    seq = 3,
                    section = "History",
                    concept = "Cardiovascular risk factors & family history",
                    synonyms = "smoking|diabetes|hypertension|cholesterol|family history|sudden cardiac death|medications",
                    critical = false,
                    negationProne = true,
                    value = "HTN/DM/Smoking/SCD",
                    whyItMatters = "Evaluates pretest probability for CAD and inherited cardiomyopathies."
                ),
                StationConceptEntity(
                    caseId = "HIST_CARDIO_CHESTPAIN_01",
                    conceptId = "H4_DIFF_AS_ACS",
                    seq = 4,
                    section = "Differentials",
                    concept = "Aortic stenosis vs ACS / Arrhythmia",
                    synonyms = "aortic stenosis|acs|angina|myocardial infarction|arrhythmia|hocm|pulmonary embolism",
                    critical = true,
                    negationProne = false,
                    value = "AS triad: angina/syncope/dyspnoea",
                    whyItMatters = "Missing severe AS risks fatal vasodilator use or delayed valve referral.",
                    linkedNodeId = "exertional syncope, angina, and a crescendo-decrescendo systolic ejection murmur"
                ),
                StationConceptEntity(
                    caseId = "HIST_CARDIO_CHESTPAIN_01",
                    conceptId = "H5_PLAN_ECHO_DRIVING",
                    seq = 5,
                    section = "Plan",
                    concept = "ECG, transthoracic echo & safety-netting (avoid exertion / driving)",
                    synonyms = "ecg|echo|echocardiogram|troponin|dvla|stop driving|avoid exertion|safety net",
                    critical = false,
                    negationProne = false,
                    value = "ECG + Echo + Driving advice",
                    whyItMatters = "Urgent echo grades valve area/gradient while driving restriction protects safety.",
                    commonMistake = "Omitting temporary driving and exercise restriction advice after unexplained syncope."
                )
            )
        ),

        // 4. Data (Level 2) — ECG & ABG Interpretation (Pericarditis / Hyperkalaemia / DKA)
        SeedStationBundle(
            station = StationEntity(
                caseId = "DATA_CARDIO_PERICARDITIS_01",
                title = "Pleuritic Chest Pain ECG & Troponin Data",
                stationType = "Data",
                level = 2,
                topicGroup = "Acute Cardiology",
                stem = "A 32-year-old woman has sharp central chest pain relieved by leaning forward after a viral URTI. Temp 37.8C, HR 102, BP 124/78. ECG shows diffuse concave ST-segment elevation across I, II, aVL, V2-V6 with PR depression in II and PR elevation in aVR. Troponin I is mildly elevated at 48 ng/L.",
                candidateInstructions = "Interpret the ECG/lab data, state your diagnosis & differential traps, and outline immediate treatment.",
                timeLimitMin = 5,
                modelAnswer = "Interpret: Sinus tachycardia with widespread saddle-shaped (concave) ST elevation and PR-segment depression across multiple vascular territories, plus PR elevation in aVR, without reciprocal ST depression. Mild troponin rise indicates myopericarditis.\n" +
                    "Diagnose: Acute viral/idiopathic myopericarditis (must differentiate from acute STEMI to avoid inappropriate thrombolysis/anticoagulation).\n" +
                    "Act: High-dose NSAID (Ibuprofen 600 mg TDS with PPI gastroprotection) plus Colchicine 500 mcg BD for 3 months to halve recurrence; restrict strenuous exercise for 3 months; perform echo to exclude significant pericardial effusion; avoid anticoagulation.",
                source = "ESC Pericardial Disease Guidelines",
                verified = true,
                guidedHint = "Compare territory distribution vs STEMI, identify PR depression + Spodick/aVR PR elevation, mild troponin = myopericarditis, NSAID + Colchicine + echo + exercise rest."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "DATA_CARDIO_PERICARDITIS_01",
                    conceptId = "D1_CONCAVE_ST_PR",
                    seq = 1,
                    section = "Interpret",
                    concept = "Diffuse concave ST elevation & PR depression",
                    synonyms = "concave st|saddle shaped|pr depression|diffuse st|widespread st|no reciprocal",
                    critical = true,
                    negationProne = true,
                    value = "Non-territorial + PR depression",
                    whyItMatters = "Differentiates pericarditis from regional convex STEMI with reciprocal depression.",
                    linkedNodeId = "acute pericarditis typically demonstrates which characteristic ECG finding"
                ),
                StationConceptEntity(
                    caseId = "DATA_CARDIO_PERICARDITIS_01",
                    conceptId = "D2_MYOPERICARDITIS",
                    seq = 2,
                    section = "Diagnose",
                    concept = "Acute pericarditis / myopericarditis (exclude STEMI)",
                    synonyms = "pericarditis|myopericarditis|viral pericarditis|rule out stemi|mimic stemi",
                    critical = true,
                    negationProne = false,
                    value = "Mild Troponin = Myopericarditis",
                    whyItMatters = "Recognising myopericarditis prevents unnecessary thrombolysis or dual antiplatelet bleeding risks.",
                    commonMistake = "Triggering thrombolysis for non-territorial saddle-shaped ST elevation."
                ),
                StationConceptEntity(
                    caseId = "DATA_CARDIO_PERICARDITIS_01",
                    conceptId = "D3_NSAID_COLCHICINE",
                    seq = 3,
                    section = "Act",
                    concept = "High-dose NSAID + Colchicine (+ PPI)",
                    synonyms = "ibuprofen|nsaid|aspirin|colchicine|ppi|omeprazole|gastroprotection",
                    critical = true,
                    negationProne = true,
                    value = "Colchicine 500 mcg BD x 3mo",
                    whyItMatters = "Colchicine added to NSAIDs significantly reduces persistent symptoms and recurrence.",
                    commonMistake = "Prescribing prednisolone first-line (increases recurrence) or omitting colchicine."
                ),
                StationConceptEntity(
                    caseId = "DATA_CARDIO_PERICARDITIS_01",
                    conceptId = "D4_ECHO_EXERCISE",
                    seq = 4,
                    section = "Act",
                    concept = "Echocardiogram for effusion & 3-month exercise restriction",
                    synonyms = "echo|echocardiogram|effusion|exercise restriction|avoid sport|no anticoagulation",
                    critical = false,
                    negationProne = true,
                    value = "Rest from sport 3 months",
                    whyItMatters = "Detects tamponade/effusion early and prevents arrhythmia during myocardial inflammation."
                )
            )
        ),

        // 5. Exam (Level 1) — Respiratory / Precordial Exam Structured Recall
        SeedStationBundle(
            station = StationEntity(
                caseId = "EXAM_CARDIO_PRECORDIAL_01",
                title = "Cardiovascular / Murmur Examination",
                stationType = "Exam",
                level = 1,
                topicGroup = "Physical Examination",
                stem = "You are asked to examine the cardiovascular system of a 58-year-old patient referred for a newly heard heart murmur.",
                candidateInstructions = "State your preparation & peripheral steps, systematic precordial inspection/palpation/auscultation with dynamic manoeuvres, and structured presentation.",
                timeLimitMin = 5,
                modelAnswer = "Introduce/Prepare: WIPE — wash hands, introduce self, confirm identity, explain & obtain consent, expose chest appropriately, position at 45 degrees.\n" +
                    "Examine: General inspection (marfanoid, scars, distress). Hands (clubbing, Janeway/Osler, splinter haemorrhages), radial pulse (rate, rhythm, collapsing/radio-radial delay), BP/brachial character. Face/neck (malar flush, corneal arcus, JVP height/hepatojugular reflux, carotid pulse). Precordium: inspect scars/heaves; palpate apex beat (5th ICS MCL) & thrills; auscultate 4 areas with diaphragm & bell alongside carotid pulse; dynamic manoeuvres (left lateral + bell for MS; sit forward full expiration for AR; Valsalva/squat if HOCM vs AS); lung bases & sacral/ankle oedema.\n" +
                    "Present: Summarise positive & pertinent negative findings, likely murmur diagnosis, and suggest ECG + transthoracic echocardiogram.",
                source = "OSCE Clinical Skills Core",
                verified = true,
                guidedHint = "WIPE + 45 deg, Hands/Radial/BP/Carotid/JVP, Apex/Heaves/Thrills, 4 Valves + Carotid timing, Left-lateral bell & Sit-forward expiration."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "EXAM_CARDIO_PRECORDIAL_01",
                    conceptId = "E1_WIPE_45",
                    seq = 1,
                    section = "Introduce/Prepare",
                    concept = "WIPE: wash hands, consent, expose chest & 45-degree position",
                    synonyms = "wipe|wash hands|introduce|consent|expose|45 degrees|45 degree",
                    critical = false,
                    negationProne = true,
                    value = "45-degree supine",
                    whyItMatters = "Standardises JVP estimation and ensures patient dignity and consent."
                ),
                StationConceptEntity(
                    caseId = "EXAM_CARDIO_PRECORDIAL_01",
                    conceptId = "E2_PERIPHERAL_JVP",
                    seq = 2,
                    section = "Examine",
                    concept = "Hands, radial/carotid pulse & JVP assessment",
                    synonyms = "hands|clubbing|splinter|radial|pulse|jvp|jugular|carotid|malar flush",
                    critical = false,
                    negationProne = true,
                    value = "Normal JVP <= 3 cm above sternal angle",
                    whyItMatters = "Detects infective endocarditis stigmata, slow-rising pulse (AS), or raised venous pressure."
                ),
                StationConceptEntity(
                    caseId = "EXAM_CARDIO_PRECORDIAL_01",
                    conceptId = "E3_APEX_HEAVES_THRILLS",
                    seq = 3,
                    section = "Examine",
                    concept = "Palpate apex beat, parasternal heave & thrills",
                    synonyms = "apex beat|5th intercostal|heave|parasternal heave|thrill|palpate precordium",
                    critical = false,
                    negationProne = true,
                    value = "5th ICS mid-clavicular line",
                    whyItMatters = "Identifies cardiomegaly, pressure/volume overload, and palpable Grade 4+ murmurs."
                ),
                StationConceptEntity(
                    caseId = "EXAM_CARDIO_PRECORDIAL_01",
                    conceptId = "E4_AUSCULTATE_MANOEUVRES",
                    seq = 4,
                    section = "Examine",
                    concept = "Auscultate 4 areas with carotid timing + dynamic manoeuvres",
                    synonyms = "auscultate|mitral|tricuspid|pulmonary|aortic|bell|left lateral|sit forward|expiration|valsalva|carotid",
                    critical = true,
                    negationProne = true,
                    value = "Bell left-lateral (MS); Lean-fwd exp (AR)",
                    whyItMatters = "Accentuation manoeuvres prevent missing low-pitched mitral stenosis or soft aortic regurgitation.",
                    commonMistake = "Auscultating without simultaneous carotid palpation to time systole vs diastole.",
                    linkedNodeId = "INCREASE the murmur intensity of Hypertrophic Obstructive Cardiomyopathy"
                ),
                StationConceptEntity(
                    caseId = "EXAM_CARDIO_PRECORDIAL_01",
                    conceptId = "E5_BASES_OEDEMA_PRESENT",
                    seq = 5,
                    section = "Present",
                    concept = "Check lung bases/oedema & summarise clearly with echo/ECG",
                    synonyms = "lung bases|crackles|oedema|edema|pedal|ankle|present|ecg|echocardiogram",
                    critical = false,
                    negationProne = false,
                    value = "ECG + Echo next",
                    whyItMatters = "Quantifies heart failure decompensation and frames clear diagnostic next steps."
                )
            )
        ),

        // 6. Communication (Level 2) — Breaking Bad News / DNACPR / Medication Error Disclosure
        SeedStationBundle(
            station = StationEntity(
                caseId = "COMM_GEN_SPIKES_01",
                title = "Explaining New Heart Failure & Starting Therapy",
                stationType = "Communication",
                level = 2,
                topicGroup = "Clinical Communication",
                stem = "Mrs Davies, 62, returns to clinic anxious about why her echocardiogram took long. Results show HFrEF (EF 32%). She fears this means an immediate heart attack.",
                candidateInstructions = "Outline how you open safely, explore her understanding/fears, and explain the diagnosis and four-pillar management using jargon-free empathy.",
                timeLimitMin = 5,
                modelAnswer = "Opening: Warm greeting, confirm comfort and who she'd like present. Assess starting perception ('What were you told the scan was looking for?') and give a gentle warning shot before results.\n" +
                    "Explore: Deliver clear chunked information ('Your heart muscle is pumping weaker than usual, called heart failure—meaning it needs support, not that it is about to stop'). Allow silence, validate fear of heart attack, explore ICE (ideas, concerns, daily function/work).\n" +
                    "Explain/Close: Reassure treatability with guideline therapies (ACEi/ARNI, beta-blocker, MRA, SGLT2i) to help symptoms & longevity, daily weights/fluid red flags, teach-back check, written summary & heart failure nurse follow-up.",
                source = "SPIKES / NICE Chronic Heart Failure",
                verified = true,
                guidedHint = "SPIKES: Perception + Warning Shot, Jargon-free chunked delivery + silence, Validate emotion & ICE, Positive treatment plan (4 pillars) + teach-back & safety net."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "COMM_GEN_SPIKES_01",
                    conceptId = "CM1_PERCEPTION_WARNING",
                    seq = 1,
                    section = "Opening",
                    concept = "Check starting perception & give warning shot",
                    synonyms = "perception|what do you know|warning shot|unfortunately|difficult news|setting|invite",
                    critical = false,
                    negationProne = true,
                    value = "SPIKES: S-P-I",
                    whyItMatters = "Calibrates explanation to patient baseline and softens emotional shock."
                ),
                StationConceptEntity(
                    caseId = "COMM_GEN_SPIKES_01",
                    conceptId = "CM2_CLEAR_JARGON_FREE",
                    seq = 2,
                    section = "Explore",
                    concept = "Jargon-free diagnosis + silence + address heart attack fear",
                    synonyms = "jargon free|plain language|weak pump|silence|pause|empathy|validate|heart attack|fears|ice|concerns",
                    critical = true,
                    negationProne = true,
                    value = "Plain terms + validate",
                    whyItMatters = "Patients often hear 'heart failure' as imminent cardiac arrest; empathy unlocks listening.",
                    commonMistake = "Overloading with ejection fraction numbers while ignoring patient distress."
                ),
                StationConceptEntity(
                    caseId = "COMM_GEN_SPIKES_01",
                    conceptId = "CM3_THERAPY_PLAN",
                    seq = 3,
                    section = "Explain/Close",
                    concept = "Explain treatable four-pillar medications & prognosis improvement",
                    synonyms = "four pillars|beta blocker|arni|ace inhibitor|sglt2|empagliflozin|mra|medications|treatable",
                    critical = false,
                    negationProne = false,
                    value = "ARNI/ACEi + BB + MRA + SGLT2i",
                    whyItMatters = "Gives structured hope anchored in mortality-reducing therapy.",
                    linkedNodeId = "reduce mortality in patients with heart failure with reduced ejection fraction"
                ),
                StationConceptEntity(
                    caseId = "COMM_GEN_SPIKES_01",
                    conceptId = "CM4_TEACHBACK_SAFETY",
                    seq = 4,
                    section = "Explain/Close",
                    concept = "Check understanding (teach-back), safety-net & follow-up",
                    synonyms = "teach back|summarise|check understanding|safety net|red flags|daily weight|leaflet|nurse|follow up",
                    critical = false,
                    negationProne = false,
                    value = "Daily weight + red flags",
                    whyItMatters = "Ensures safe home self-monitoring for worsening fluid overload."
                )
            )
        ),

        // 7. Procedure (Level 2) — Sterile ABG / Blood Culture / Cannulation
        SeedStationBundle(
            station = StationEntity(
                caseId = "PROC_ABG_RADIAL_01",
                title = "Radial Arterial Blood Gas (ABG) Sampling",
                stationType = "Procedure",
                level = 2,
                topicGroup = "Acute Procedures",
                stem = "A 71-year-old man with COPD exacerbation requires an urgent radial ABG on 28% Venturi oxygen.",
                candidateInstructions = "Outline pre-procedure checks (consent, contraindications, Allen's test), aseptic technique & angle of needle entry, and post-procedure safety/sample handling.",
                timeLimitMin = 5,
                modelAnswer = "Prepare: Confirm identity, explain procedure/risks (pain, haematoma, vasospasm) and gain consent. Check contraindications (anticoagulation/coagulopathy, AV fistula, local infection). Perform modified Allen's test to confirm ulnar collateral flow. Wash hands, gloves, gather heparinised ABG syringe, chlorhexidine wipe, gauze, sharps bin, local anaesthetic (if awake protocol).\n" +
                    "Perform: Palpate radial pulse with non-dominant index/middle fingers; clean skin and allow 30s to dry. Insert needle bevel-up at 30–45 degrees aiming toward pulse until pulsatile flashback fills syringe (~1–2 mL); remove needle cleanly.\n" +
                    "Safety/Close: Apply firm direct pressure for >= 5 minutes (longer if anticoagulated), engage safety needle/cap and dispose directly in sharps bin. Expel air bubbles immediately, note FiO2 (28%) and temperature, run sample promptly (< 10–15 min) & thank patient.",
                source = "OSCE Practical Procedures",
                verified = true,
                guidedHint = "Consent + Contras + Modified Allen's test, Aseptic dry 30s + 30-45 deg radial puncture, >= 5 min direct pressure + sharps bin + label FiO2 & expel air."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "PROC_ABG_RADIAL_01",
                    conceptId = "P1_CONSENT_ALLEN",
                    seq = 1,
                    section = "Prepare",
                    concept = "Consent, contraindications & modified Allen's test",
                    synonyms = "consent|explain|contraindication|anticoagulant|allen|allen's test|ulnar collateral|fistula",
                    critical = true,
                    negationProne = true,
                    value = "Capillary refill < 5-10s",
                    whyItMatters = "Verifies dual palmar collateral supply before puncturing the radial artery.",
                    commonMistake = "Puncturing a limb with an AV fistula or omitting Allen's collateral assessment."
                ),
                StationConceptEntity(
                    caseId = "PROC_ABG_RADIAL_01",
                    conceptId = "P2_ASEPTIC_ANGLE",
                    seq = 2,
                    section = "Perform",
                    concept = "Aseptic prep, heparinised syringe & 30-45 deg needle entry",
                    synonyms = "aseptic|chlorhexidine|gloves|heparinised|30-45|45 degrees|bevel up|pulsatile flashback",
                    critical = false,
                    negationProne = true,
                    value = "30-45 deg bevel up",
                    whyItMatters = "Minimises infection and transfixing posterior arterial wall.",
                    alternatives = "Infiltrate 1% lidocaine over radial artery before puncture"
                ),
                StationConceptEntity(
                    caseId = "PROC_ABG_RADIAL_01",
                    conceptId = "P3_PRESSURE_SHARPS",
                    seq = 3,
                    section = "Safety/Close",
                    concept = "Direct firm pressure (>= 5 min) & immediate sharps disposal",
                    synonyms = "pressure|5 minutes|five minutes|haematoma|hematoma|sharps bin|never resheath",
                    critical = true,
                    negationProne = true,
                    value = ">= 5 minutes firm pressure",
                    whyItMatters = "Arterial pressure causes rapid compartment haematoma or nerve compression without sustained pressure.",
                    commonMistake = "Asking patient to hold gauze casually for 30 seconds or resheathing needle manually."
                ),
                StationConceptEntity(
                    caseId = "PROC_ABG_RADIAL_01",
                    conceptId = "P4_AIR_FIO2_LAB",
                    seq = 4,
                    section = "Safety/Close",
                    concept = "Expel air bubbles, document FiO2 (28%) & analyse promptly",
                    synonyms = "air bubbles|expel air|fio2|oxygen concentration|28%|label|ice|10 minutes",
                    critical = false,
                    negationProne = true,
                    value = "Record FiO2 28%; zero air",
                    whyItMatters = "Air bubbles falsely elevate PaO2 and lower PaCO2; blood gas interpretation requires known FiO2."
                )
            )
        ),

        // 8. Presentation (Level 4 — High-Pressure Handover / SBAR)
        SeedStationBundle(
            station = StationEntity(
                caseId = "PRES_SBAR_SVT_01",
                title = "Acute Arrhythmia Handover & Escalation (SBAR)",
                stationType = "Presentation",
                level = 4,
                topicGroup = "Acute Cardiology",
                stem = "You assessed a 44-year-old woman in resus with narrow-complex regular tachycardia at 196 bpm after coffee excess. Valsalva failed; BP is stable at 112/72, no chest pain.",
                candidateInstructions = "Present a crisp SBAR handover to the cardiology registrar: clear Situation/Summary, objective Assessment & ECG findings, and immediate Plan/drug dose.",
                timeLimitMin = 5,
                modelAnswer = "Summary: I am Dr [Name] calling about [Patient, age 44] in Resus Bed 2 with acute regular narrow-complex SVT at 196 bpm unresponsive to Valsalva.\n" +
                    "Assessment: Airway/breathing clear, SpO2 99% on air, haemodynamically stable (BP 112/72, alert, no angina/pulmonary oedema). 12-lead ECG confirms regular narrow QRS tachycardia without visible flutter waves; U&Es/K+/Mg2+ sent.\n" +
                    "Plan: Continuous 3-lead ECG rhythm strip running, wide-bore antecubital IV cannula ready. Requesting confirmation to give Adenosine 6 mg rapid IV bolus + 0.9% NaCl flush (then 12 mg -> 18 mg if needed, avoiding if asthma/WPW suspicion) and warn patient of transient flushing/chest tightness; synchronised DC cardioversion if adverse signs develop.",
                source = "ALS Tachycardia Algorithm",
                verified = true,
                twistText = "During prep her BP drops to 78/48 and she develops crushing chest pain. Update your immediate Action!",
                twistTimeSec = 145,
                guidedHint = "SBAR structure: Who/Where/Problem, Stability + ECG + Electrolytes, Large-bore cannula + Adenosine 6mg/12mg/18mg + adverse-sign DC cardioversion."
            ),
            concepts = listOf(
                StationConceptEntity(
                    caseId = "PRES_SBAR_SVT_01",
                    conceptId = "PR1_SBAR_IDENTIFY",
                    seq = 1,
                    section = "Summary",
                    concept = "SBAR Situation: name, location & acute narrow-complex SVT",
                    synonyms = "sbar|situation|resus|svt|supraventricular tachycardia|narrow complex|196",
                    critical = false,
                    negationProne = false,
                    value = "Clear Situation opening",
                    whyItMatters = "Frames urgency and exact location in the first 10 seconds."
                ),
                StationConceptEntity(
                    caseId = "PRES_SBAR_SVT_01",
                    conceptId = "PR2_STABILITY_ADVERSE",
                    seq = 2,
                    section = "Assessment",
                    concept = "Confirm haemodynamic stability (no adverse signs) & ECG",
                    synonyms = "stable|no adverse|bp 112|chest pain|shock|syncope|heart failure|ecg|electrolytes",
                    critical = true,
                    negationProne = true,
                    value = "Screen 4 ALS adverse signs",
                    whyItMatters = "Presence of shock, syncope, myocardial ischaemia, or heart failure mandates immediate DC cardioversion.",
                    commonMistake = "Giving adenosine after the patient becomes hypotensive instead of shock."
                ),
                StationConceptEntity(
                    caseId = "PRES_SBAR_SVT_01",
                    conceptId = "PR3_ADENOSINE_DOSE",
                    seq = 3,
                    section = "Plan",
                    concept = "IV Adenosine rapid push + saline flush (6 mg -> 12 mg -> 18 mg)",
                    synonyms = "adenosine|6mg|6 mg|12mg|18mg|rapid bolus|flush|antecubital|warn patient|impending doom",
                    critical = true,
                    negationProne = true,
                    value = "6 mg IV rapid + flush",
                    whyItMatters = "Adenosine half-life is <10 seconds; needs large proximal vein, fast flush, and rhythm strip recording.",
                    commonMistake = "Infusing slowly or failing to warn patient about brief chest tightness/flushing.",
                    linkedNodeId = "hemodynamically stable supraventricular tachycardia"
                ),
                StationConceptEntity(
                    caseId = "PRES_SBAR_SVT_01",
                    conceptId = "PR4_CARDIOVERSION_FALLBACK",
                    seq = 4,
                    section = "Plan",
                    concept = "Synchronised DC cardioversion if adverse signs develop",
                    synonyms = "cardioversion|dc cardioversion|synchronised|synchronized|sedation|shock|unstable",
                    critical = false,
                    negationProne = false,
                    value = "Synchronised DC shock",
                    whyItMatters = "Immediate defibrillator backup is mandatory during adenosine or deterioration."
                )
            )
        )
    )
}
