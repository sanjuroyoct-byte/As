package com.example.data

import com.example.model.McqQuestion
import com.example.model.McqTest
import com.example.model.TestCategory

object PreloadedData {

    const val WEEK_4_TEST_ID = "neet_pg_cumulative_week_4"

    val week4Test: McqTest = McqTest(
        id = WEEK_4_TEST_ID,
        title = "NEET-PG Cumulative Weekend Test – Week 4",
        subjectTag = "ENT • Ophthal • PSM • FMT",
        durationMinutes = 60,
        isAssigned = true,
        createdAt = 1732924800000L,
        testCategory = TestCategory.WEEKEND,
        scheduledDate = "2026-11-22",
        syllabusNotes = "Weeks 1–4 Cumulative: ENT, Ophthalmology, PSM, Forensic Medicine",
        questions = listOf(
            // ==================== ENT (Q1 - Q13) ====================
            McqQuestion(
                id = "w4_q1",
                subject = "ENT",
                stem = "A 29-year-old woman reports progressive bilateral hearing loss that worsened noticeably during her second pregnancy. She hears speech better in noisy environments. Otoscopy reveals a flamingo-pink blush over the promontory. Pure tone audiometry is most likely to demonstrate:",
                options = listOf(
                    "Air-conduction dip at 4000 Hz",
                    "Bone-conduction dip at 2000 Hz",
                    "Low-frequency sensorineural hearing loss",
                    "Flat sensorineural curve across all frequencies"
                ),
                correctIndex = 1,
                explanation = "Otosclerosis presents with Paracusis Willisii, Schwartze sign (flamingo-pink promontory due to active spongiotic hypervascularity), and a classic bone-conduction dip at 2000 Hz called Carhart's notch."
            ),
            McqQuestion(
                id = "w4_q2",
                subject = "ENT",
                stem = "A 66-year-old man with poorly controlled type 2 diabetes mellitus presents with severe, throbbing nocturnal otalgia and purulent otorrhea unresponsive to topical antibiotics. Examination shows granulation tissue at the bony-cartilaginous junction of the external auditory canal and a right facial nerve palsy. What is the most likely causative organism?",
                options = listOf(
                    "Staphylococcus aureus",
                    "Aspergillus niger",
                    "Pseudomonas aeruginosa",
                    "Streptococcus pneumoniae"
                ),
                correctIndex = 2,
                explanation = "Malignant (necrotizing) otitis externa occurs in elderly diabetics or immunocompromised patients, classically caused by Pseudomonas aeruginosa, presenting with nocturnal pain, canal granulations, and CN VII palsy."
            ),
            McqQuestion(
                id = "w4_q3",
                subject = "ENT",
                stem = "A 15-year-old adolescent boy presents with recurrent, profuse, unprovoked epistaxis and progressive unilateral nasal obstruction. Contrast-enhanced CT shows a vascular nasopharyngeal mass widening the sphenopalatine foramen and bowing the posterior wall of the maxillary sinus anteriorly. Which statement regarding management is most accurate?",
                options = listOf(
                    "Incisional office biopsy should be performed before imaging",
                    "Preoperative embolization followed by surgical excision is the treatment of choice",
                    "Primary external beam radiotherapy is preferred in all Stage I lesions",
                    "Systemic corticosteroids induce permanent regression"
                ),
                correctIndex = 1,
                explanation = "Juvenile nasopharyngeal angiofibroma (JNA) shows the Holman-Miller (antral) sign on CT. Biopsy is contraindicated due to torrential hemorrhage; preoperative embolization followed by surgical excision is standard."
            ),
            McqQuestion(
                id = "w4_q4",
                subject = "ENT",
                stem = "A 42-year-old man experiences episodic rotatory vertigo lasting 2 to 3 hours accompanied by fluctuating low-frequency hearing loss, roaring tinnitus, and aural fullness. Electrocochleography is most likely to reveal:",
                options = listOf(
                    "Decreased summating potential to action potential ratio (<0.3)",
                    "Elevated summating potential to action potential ratio (>0.45)",
                    "Absent Wave I on BERA",
                    "Type B flat tympanogram"
                ),
                correctIndex = 1,
                explanation = "Meniere's disease (endolymphatic hydrops) is characterized by episodic vertigo, fluctuating SNHL, tinnitus, and aural fullness. Electrocochleography demonstrates an elevated SP/AP ratio (>0.45)."
            ),
            McqQuestion(
                id = "w4_q5",
                subject = "ENT",
                stem = "Following total thyroidectomy, a patient develops a breathy, weak voice with aspiration on liquids. Laryngoscopy demonstrates a paralyzed right vocal fold resting in the cadaveric (intermediate) position. Which nerve injury explains this finding?",
                options = listOf(
                    "Unilateral recurrent laryngeal nerve injury alone",
                    "External branch of superior laryngeal nerve injury alone",
                    "Combined recurrent and superior laryngeal nerve injury (high vagal)",
                    "Glossopharyngeal nerve injury"
                ),
                correctIndex = 2,
                explanation = "Isolated recurrent laryngeal nerve palsy places the vocal cord in the paramedian position (due to unopposed cricothyroid adduction). Combined RLN + SLN palsy paralyzes all intrinsic muscles, leaving the cord in the cadaveric position."
            ),
            McqQuestion(
                id = "w4_q6",
                subject = "ENT",
                stem = "A 9-year-old child presents with a high fever, muffled 'hot potato' voice, trismus, and severe unilateral odynophagia. Intraoral examination shows marked medial displacement of the left tonsil and deviation of the uvula toward the right. What is the immediate next step in management?",
                options = listOf(
                    "Immediate needle aspiration or incision and drainage with IV antibiotics",
                    "Immediate emergency tonsillectomy without antibiotics",
                    "Oral antihistamines and warm saline gargles only",
                    "Lateral neck X-ray followed by outpatient follow-up"
                ),
                correctIndex = 0,
                explanation = "Peritonsillar abscess (Quinsy) causes trismus, hot-potato voice, and contralateral uvular deviation. Management consists of drainage (needle aspiration or I&D) plus IV antibiotics covering Group A Strep and anaerobes."
            ),
            McqQuestion(
                id = "w4_q7",
                subject = "ENT",
                stem = "A 38-year-old man develops progressive unilateral sensorineural hearing loss and imbalance. Corneal reflex is diminished on the affected side, and Hitselberger's sign (hypoesthesia of the posterior-superior external auditory canal) is positive. Which nerve is the tumor most commonly arising from?",
                options = listOf(
                    "Cochlear division of CN VIII",
                    "Inferior vestibular division of CN VIII",
                    "Facial nerve (CN VII)",
                    "Glossopharyngeal nerve (CN IX)"
                ),
                correctIndex = 1,
                explanation = "Acoustic neuroma (vestibular schwannoma) most commonly arises from Schwann cells of the inferior vestibular division of CN VIII, compressing CN VII (Hitselberger's sign) and CN V (loss of corneal reflex)."
            ),
            McqQuestion(
                id = "w4_q8",
                subject = "ENT",
                stem = "A patient with chronic suppurative otitis media develops foul-smelling, scanty ear discharge and an attic perforation. High-resolution CT of the temporal bone shows erosion of the scutum. During fistula testing, pressure over the tragus produces vertigo and nystagmus toward the diseased ear. The most likely site of erosion is:",
                options = listOf(
                    "Superior semicircular canal",
                    "Lateral semicircular canal",
                    "Posterior semicircular canal",
                    "Cochlear promontory"
                ),
                correctIndex = 1,
                explanation = "Atticoantral CSOM with cholesteatoma erodes the scutum and most commonly involves the lateral semicircular canal because of its prominent bulge in the medial wall of the aditus/antrum."
            ),
            McqQuestion(
                id = "w4_q9",
                subject = "ENT",
                stem = "A 52-year-old woman has a 4-day history of severe mandibular toothache followed by rapidly spreading brawny, tender swelling of the bilateral submandibular and sublingual spaces, elevation of the tongue, and drooling. What is the greatest immediate threat to life in this condition?",
                options = listOf(
                    "Cavernous sinus thrombosis",
                    "Acute airway obstruction from posterior tongue displacement",
                    "Internal carotid artery blowout",
                    "Acute mediastinal tamponade"
                ),
                correctIndex = 1,
                explanation = "Ludwig's angina is a rapidly progressive cellulitis of the submandibular/sublingual spaces. Airway compromise due to elevation and posterior displacement of the tongue is the leading cause of mortality."
            ),
            McqQuestion(
                id = "w4_q10",
                subject = "ENT",
                stem = "An elderly hypertensive patient presents with brisk posterior epistaxis not controlled by anterior nasal packing. Which arterial plexus located beneath the posterior end of the inferior turbinate is most likely bleeding?",
                options = listOf(
                    "Kiesselbach's plexus (Little's area)",
                    "Woodruff's plexus",
                    "Batson's venous plexus",
                    "Pterygoid venous plexus"
                ),
                correctIndex = 1,
                explanation = "Posterior epistaxis in older hypertensive adults typically originates from Woodruff's plexus (sphenopalatine and posterior pharyngeal venous/arterial network) inferior to the posterior end of the inferior turbinate."
            ),
            McqQuestion(
                id = "w4_q11",
                subject = "ENT",
                stem = "A 24-year-old man from southern India who frequently bathes in stagnant ponds presents with a friable, strawberry-like, bleeding polypoidal mass attached to the nasal septum. Histopathology shows large thick-walled sporangia packed with endospores. What is the treatment of choice?",
                options = listOf(
                    "Oral itraconazole for 6 months",
                    "Amphotericin B infusion",
                    "Surgical excision with electrocautery of the base",
                    "Topical mometasone nasal spray"
                ),
                correctIndex = 2,
                explanation = "Rhinosporidiosis (caused by Rhinosporidium seeberi) presents as a vascular 'strawberry' polyp. Antifungals are largely ineffective; wide surgical excision with electrocautery of the base prevents recurrence."
            ),
            McqQuestion(
                id = "w4_q12",
                subject = "ENT",
                stem = "A 45-year-old patient with acute mastoiditis develops a fluctuant, tender swelling in the upper neck deep to the sternocleidomastoid muscle following perforation of the medial aspect of the mastoid tip. This complication is known as:",
                options = listOf(
                    "Citelli's abscess",
                    "Bezold's abscess",
                    "Luc's abscess",
                    "Gradenigo's syndrome"
                ),
                correctIndex = 1,
                explanation = "Bezold's abscess forms when pus breaks through the thin medial cortex of the mastoid tip into the digastric groove and tracks deep to the sternocleidomastoid muscle."
            ),
            McqQuestion(
                id = "w4_q13",
                subject = "ENT",
                stem = "During Weber tuning fork testing (512 Hz) on a patient with right-sided conductive hearing loss and normal left ear hearing, where is the sound lateralized, and what is the expected Rinne test result on the right?",
                options = listOf(
                    "Weber lateralizes to left; Rinne positive on right",
                    "Weber lateralizes to right; Rinne negative on right",
                    "Weber central; Rinne negative on right",
                    "Weber lateralizes to right; Rinne positive on right"
                ),
                correctIndex = 1,
                explanation = "In right conductive hearing loss, Weber lateralizes to the affected (right) ear due to absence of ambient masking noise, and Rinne is negative (BC > AC) on the right."
            ),

            // ==================== OPHTHALMOLOGY (Q14 - Q26) ====================
            McqQuestion(
                id = "w4_q14",
                subject = "Ophthalmology",
                stem = "A 62-year-old hypermetropic woman presents to the emergency department at night with sudden excruciating right eye pain, colored halos around lights, nausea, and vomiting. On examination, the cornea is hazy, the anterior chamber is shallow, the pupil is mid-dilated and non-reactive, and intraocular pressure is 58 mmHg. Which agent is contraindicated in her acute management?",
                options = listOf(
                    "Intravenous mannitol",
                    "Oral acetazolamide",
                    "Topical pilocarpine",
                    "Topical atropine"
                ),
                correctIndex = 3,
                explanation = "This is acute angle-closure glaucoma. Atropine causes mydriasis and further crowds the iridocorneal angle, worsening pupillary block and IOP. Initial therapy lowers IOP (acetazolamide, mannitol, timolol) followed by pilocarpine and laser iridotomy."
            ),
            McqQuestion(
                id = "w4_q15",
                subject = "Ophthalmology",
                stem = "A 2-year-old child is brought for a white pupillary reflex (leukocoria) noticed in flash photographs. B-scan ultrasonography reveals an intraocular mass with intralesional calcification. Histopathology after enucleation is most likely to demonstrate:",
                options = listOf(
                    "Birbeck granules",
                    "Flexner-Wintersteiner rosettes",
                    "Call-Exner bodies",
                    "Dalen-Fuchs nodules"
                ),
                correctIndex = 1,
                explanation = "Retinoblastoma presents with leukocoria and intraocular calcification on USG/CT. Flexner-Wintersteiner rosettes (tumor cells arranged around a central lumen) are characteristic histopathological features."
            ),
            McqQuestion(
                id = "w4_q16",
                subject = "Ophthalmology",
                stem = "A 58-year-old man with hypertension and carotid atherosclerosis develops sudden, painless, profound vision loss in his left eye down to hand movements. Fundus examination shows a pale, milky-white edematous retina with a bright cherry-red spot at the macula and a relative afferent pupillary defect. What is the diagnosis?",
                options = listOf(
                    "Central retinal vein occlusion",
                    "Central retinal artery occlusion",
                    "Exudative age-related macular degeneration",
                    "Posterior vitreous detachment"
                ),
                correctIndex = 1,
                explanation = "Central retinal artery occlusion (CRAO) causes sudden painless monocular blindness, ischemic whitening of the inner retinal layers, and a cherry-red spot at the fovea where the choroidal circulation shines through."
            ),
            McqQuestion(
                id = "w4_q17",
                subject = "Ophthalmology",
                stem = "A 31-year-old man sustains a penetrating injury to the right eye with uveal prolapse. Six weeks later, he develops bilateral granulomatous panuveitis with mutton-fat keratic precipitates and yellow-white subretinal nodules in the uninjured left eye. What are these retinal pigment epithelium lesions called?",
                options = listOf(
                    "Koeppe nodules",
                    "Busacca nodules",
                    "Dalen-Fuchs nodules",
                    "Roth spots"
                ),
                correctIndex = 2,
                explanation = "Sympathetic ophthalmia is a bilateral granulomatous panuveitis triggered by penetrating ocular trauma to the exciting eye. Dalen-Fuchs nodules (epithelioid cell collections between Bruch's membrane and RPE) are characteristic."
            ),
            McqQuestion(
                id = "w4_q18",
                subject = "Ophthalmology",
                stem = "A 65-year-old man presents with unilateral vesicular rash involving the forehead, upper eyelid, and the tip of the nose. Which sign indicates heightened risk of ocular involvement via the nasociliary nerve?",
                options = listOf(
                    "Munson's sign",
                    "Hutchinson's sign",
                    "Vogt's striae",
                    "Seidel's sign"
                ),
                correctIndex = 1,
                explanation = "Hutchinson's sign—vesicles on the tip or side of the nose in herpes zoster ophthalmicus—indicates nasociliary nerve (V1) involvement and strongly predicts corneal/uveal complications."
            ),
            McqQuestion(
                id = "w4_q19",
                subject = "Ophthalmology",
                stem = "A 19-year-old student with allergic vernal keratoconjunctivitis complains of frequent changes in spectacle cylinder power. Slit-lamp shows Fleischer's ring and Vogt's striae, and on downgaze the lower eyelid shows an angular V-shaped indentation. What is this eyelid sign?",
                options = listOf(
                    "Arlt's line",
                    "Munson's sign",
                    "Dalrymple's sign",
                    "Von Graefe's sign"
                ),
                correctIndex = 1,
                explanation = "Munson's sign is the V-shaped angulation of the lower lid margin on downward gaze caused by the conical protrusion of the cornea in advanced keratoconus."
            ),
            McqQuestion(
                id = "w4_q20",
                subject = "Ophthalmology",
                stem = "According to the WHO grading of xerophthalmia, which clinical stage corresponds to Code X1B?",
                options = listOf(
                    "Night blindness",
                    "Conjunctival xerosis",
                    "Bitot's spots",
                    "Keratomalacia involving more than one-third of cornea"
                ),
                correctIndex = 2,
                explanation = "WHO Xerophthalmia classification: XN = Night blindness, X1A = Conjunctival xerosis, X1B = Bitot's spots, X2 = Corneal xerosis, X3A = Corneal ulceration <1/3, X3B = Keratomalacia >=1/3, XS = Corneal scar, XF = Xerophthalmic fundus."
            ),
            McqQuestion(
                id = "w4_q21",
                subject = "Ophthalmology",
                stem = "A 54-year-old man with poorly controlled diabetes mellitus undergoes dilated fundoscopy. Which finding definitively classifies his disease as Proliferative Diabetic Retinopathy (PDR)?",
                options = listOf(
                    "Cotton-wool spots and venous beading",
                    "Intraretinal microvascular abnormalities (IRMA)",
                    "Hard exudates forming a macular star",
                    "Neovascularization of the optic disc (NVD) or elsewhere (NVE)"
                ),
                correctIndex = 3,
                explanation = "Neovascularization (NVD or NVE) is the hallmark distinguishing Proliferative Diabetic Retinopathy from Non-Proliferative Diabetic Retinopathy (NPDR)."
            ),
            McqQuestion(
                id = "w4_q22",
                subject = "Ophthalmology",
                stem = "A 24-year-old man with neuropsychiatric symptoms and elevated hepatic transaminases is referred for slit-lamp examination, which reveals a golden-brown pigment ring in Descemet's membrane at the corneal periphery. This finding is:",
                options = listOf(
                    "Hudson-Stahli line",
                    "Kayser-Fleischer ring",
                    "Krukenberg's spindle",
                    "Vossius ring"
                ),
                correctIndex = 1,
                explanation = "Kayser-Fleischer ring is copper deposition in Descemet's membrane seen in Wilson's disease (hepatolenticular degeneration), starting superiorly and inferiorly before becoming circumferential."
            ),
            McqQuestion(
                id = "w4_q23",
                subject = "Ophthalmology",
                stem = "A 52-year-old myopic patient notices a sudden shower of floaters and photopsia (flashes of light) in the right eye, followed by a dark curtain descending across the superior visual field. Which type of retinal detachment is most likely?",
                options = listOf(
                    "Tractional retinal detachment",
                    "Exudative retinal detachment",
                    "Rhegmatogenous retinal detachment",
                    "Central serous chorioretinopathy"
                ),
                correctIndex = 2,
                explanation = "High myopia predisposes to lattice degeneration and retinal tears. Flashes (vitreoretinal traction), floaters, and a progressing visual field curtain indicate rhegmatogenous retinal detachment."
            ),
            McqQuestion(
                id = "w4_q24",
                subject = "Ophthalmology",
                stem = "A patient with neurosyphilis has bilateral small, irregular pupils that fail to constrict to bright light but constrict briskly when focusing on a near object held 15 cm away. Where is the most likely site of the lesion?",
                options = listOf(
                    "Edinger-Westphal nucleus",
                    "Pretectal region of the dorsal midbrain",
                    "Ciliary ganglion",
                    "Optic chiasm"
                ),
                correctIndex = 1,
                explanation = "Argyll Robertson pupil shows light-near dissociation (accommodates but does not react to light) due to a lesion in the dorsal midbrain/pretectal area sparing the ventral accommodation pathway."
            ),
            McqQuestion(
                id = "w4_q25",
                subject = "Ophthalmology",
                stem = "During evaluation of a child from an endemic area for trachoma, the ophthalmologist observes scarred depressions along the superior limbus representing healed limbal follicles. What are these pathognomonic pits called?",
                options = listOf(
                    "Horner-Trantas dots",
                    "Herbert's pits",
                    "Elschnig's pearls",
                    "Bitot's spots"
                ),
                correctIndex = 1,
                explanation = "Herbert's pits are depressed pigmented scars at the upper limbus formed after resolution of limbal follicles in trachoma (Chlamydia trachomatis serovars A, B, Ba, C)."
            ),
            McqQuestion(
                id = "w4_q26",
                subject = "Ophthalmology",
                stem = "A 60-year-old woman develops unilateral headache, anosmia, ipsilateral optic atrophy, and contralateral papilledema. Which condition produces this classic triad/syndrome?",
                options = listOf(
                    "Foster-Kennedy syndrome from a frontal lobe/olfactory groove meningioma",
                    "Tolosa-Hunt syndrome from cavernous sinus granuloma",
                    "Pseudotumor cerebri",
                    "Leber hereditary optic neuropathy"
                ),
                correctIndex = 0,
                explanation = "Foster-Kennedy syndrome is caused by an anterior cranial fossa tumor (e.g., olfactory groove meningioma) causing direct ipsilateral optic nerve compression (atrophy + anosmia) and raised ICP (contralateral papilledema)."
            ),

            // ==================== PSM / COMMUNITY MEDICINE (Q27 - Q39) ====================
            McqQuestion(
                id = "w4_q27",
                subject = "PSM",
                stem = "A new rapid screening test for pulmonary tuberculosis is evaluated in a population with low disease prevalence (1%) versus a referral clinic with high prevalence (40%). Assuming intrinsic test performance remains unchanged, which metric increases markedly in the high-prevalence clinic?",
                options = listOf(
                    "Sensitivity",
                    "Specificity",
                    "Positive Predictive Value (PPV)",
                    "False negative rate"
                ),
                correctIndex = 2,
                explanation = "Sensitivity and specificity are intrinsic properties of a screening test independent of prevalence. Predictive values depend heavily on prevalence: as prevalence increases, PPV increases and NPV decreases."
            ),
            McqQuestion(
                id = "w4_q28",
                subject = "PSM",
                stem = "To investigate whether a rare congenital cardiac defect (incidence 1 in 8,000 births) is associated with first-trimester maternal exposure to a novel antiemetic, researchers enroll 120 affected infants and 240 healthy newborns and compare maternal prescription histories. Which measure of association is directly calculated?",
                options = listOf(
                    "Relative Risk",
                    "Attributable Risk",
                    "Odds Ratio",
                    "Incidence Rate Ratio"
                ),
                correctIndex = 2,
                explanation = "This is a case-control study (ideal for rare diseases). Because incidence cannot be measured directly, Odds Ratio is calculated as an estimate of Relative Risk."
            ),
            McqQuestion(
                id = "w4_q29",
                subject = "PSM",
                stem = "During routine cold-chain inspection at a Primary Health Centre, the Medical Officer examines the Vaccine Vial Monitor (VVM) on an oral polio vaccine vial and notes that the inner square is the exact same color as the outer reference circle. What action must be taken?",
                options = listOf(
                    "Use the vial immediately within the next 2 hours",
                    "Place it in the freezer compartment for 24 hours before use",
                    "Discard the vial immediately and do not administer",
                    "Use only for booster doses"
                ),
                correctIndex = 2,
                explanation = "A VVM reaches its discard point (Stage 3) when the inner square matches the outer circle in color, or Stage 4 when it is darker. Stages 3 and 4 vials must be discarded immediately."
            ),
            McqQuestion(
                id = "w4_q30",
                subject = "PSM",
                stem = "Under Biomedical Waste Management Rules in India, a blood-soaked surgical dressing and an amputated necrotic toe must be disposed of in which color-coded bag?",
                options = listOf(
                    "Red bag",
                    "Yellow bag",
                    "White translucent puncture-proof container",
                    "Blue cardboard box"
                ),
                correctIndex = 1,
                explanation = "Human anatomical waste, soiled dressings/cotton contaminated with blood or body fluids, and discarded medicines go into the Yellow bag (incineration/deep burial). Red is for recyclable contaminated plastics/tubing."
            ),
            McqQuestion(
                id = "w4_q31",
                subject = "PSM",
                stem = "School health authorities launch a nutrition and physical activity curriculum encouraging healthy eating habits in 8-year-old children before obesity or hypertension risk factors ever emerge in the community. This represents which level of prevention?",
                options = listOf(
                    "Primordial prevention",
                    "Primary prevention",
                    "Secondary prevention",
                    "Tertiary prevention"
                ),
                correctIndex = 0,
                explanation = "Primordial prevention aims to prevent the emergence and development of risk factors themselves in a population (e.g., lifestyle/diet education in children before habits form)."
            ),
            McqQuestion(
                id = "w4_q32",
                subject = "PSM",
                stem = "In a community study, a disease has a basic reproduction number (R0) of 5. What minimum proportion of the population must be effectively immunized to achieve herd immunity and interrupt transmission?",
                options = listOf(
                    "50%",
                    "60%",
                    "80%",
                    "95%"
                ),
                correctIndex = 2,
                explanation = "Herd immunity threshold (HIT) = 1 - (1 / R0). For R0 = 5, HIT = 1 - 1/5 = 4/5 = 0.80, or 80%."
            ),
            McqQuestion(
                id = "w4_q33",
                subject = "PSM",
                stem = "A researcher compares mean systolic blood pressure across four independent groups (Placebo, Drug A, Drug B, and Drug C) where values are normally distributed. Which statistical test is most appropriate for initial comparison?",
                options = listOf(
                    "Chi-square test",
                    "Unpaired Student's t-test",
                    "One-way ANOVA (F-test)",
                    "McNemar's test"
                ),
                correctIndex = 2,
                explanation = "One-way ANOVA compares the means of three or more independent groups with continuous normally distributed data. Student's t-test is limited to 2 groups; Chi-square is for categorical data."
            ),
            McqQuestion(
                id = "w4_q34",
                subject = "PSM",
                stem = "In a cohort of 200 couples using combined oral contraceptive pills for 18 months (3,600 woman-months), 6 unintended pregnancies occur. What is the Pearl Index per 100 woman-years?",
                options = listOf(
                    "1.0",
                    "2.0",
                    "4.0",
                    "6.0"
                ),
                correctIndex = 1,
                explanation = "Pearl Index = (Accidental pregnancies / Total months of exposure) x 1200 = (6 / 3600) x 1200 = 2.0 pregnancies per 100 woman-years."
            ),
            McqQuestion(
                id = "w4_q35",
                subject = "PSM",
                stem = "Under India's Open Vial Policy, partially used multi-dose vials returned from an immunization session can be reused in subsequent sessions for up to 28 days (if cold chain and VVM are intact) for ALL of the following vaccines EXCEPT:",
                options = listOf(
                    "Pentavalent vaccine",
                    "Oral Polio Vaccine (OPV)",
                    "Hepatitis B vaccine",
                    "BCG and Measles-Rubella (MR) vaccines"
                ),
                correctIndex = 3,
                explanation = "Reconstituted freeze-dried vaccines without preservatives—BCG, Measles/MR, and Japanese Encephalitis—must be discarded at the end of the session (within 4 hours for BCG/MR, 2 hours for JE) and are excluded from the Open Vial Policy."
            ),
            McqQuestion(
                id = "w4_q36",
                subject = "PSM",
                stem = "A public health officer uses Horrock's apparatus to estimate the chlorine demand of well water during a cholera outbreak. A distinct blue color first appears in the 4th cup after adding starch-iodide indicator. How much bleaching powder is needed to disinfect 455 liters (100 gallons) of this water?",
                options = listOf(
                    "2 grams",
                    "4 grams",
                    "8 grams",
                    "16 grams"
                ),
                correctIndex = 2,
                explanation = "In Horrock's test, each cup showing blue color with starch-iodide corresponds to 2 grams of bleaching powder needed per 455 liters (100 gallons) of water. Blue color appearing in the 4th cup indicates 4 x 2 = 8 grams."
            ),
            McqQuestion(
                id = "w4_q37",
                subject = "PSM",
                stem = "Which composite health indicator combines Years of Life Lost (YLL) due to premature mortality and Years Lived with Disability (YLD) to quantify the overall burden of disease?",
                options = listOf(
                    "Sullivan's Index",
                    "Physical Quality of Life Index (PQLI)",
                    "Disability-Adjusted Life Years (DALY)",
                    "Human Development Index (HDI)"
                ),
                correctIndex = 2,
                explanation = "DALY = YLL + YLD. One DALY represents the loss of one healthy year of life. Sullivan's index measures expectation of life free of disability."
            ),
            McqQuestion(
                id = "w4_q38",
                subject = "PSM",
                stem = "In a clinical trial evaluating a new statin, the 5-year incidence of myocardial infarction is 4% in the treatment arm and 10% in the placebo arm. What is the Number Needed to Treat (NNT) to prevent one myocardial infarction over 5 years?",
                options = listOf(
                    "6",
                    "10",
                    "17",
                    "25"
                ),
                correctIndex = 2,
                explanation = "Absolute Risk Reduction (ARR) = 10% - 4% = 6% (0.06). NNT = 1 / ARR = 1 / 0.06 = 16.67, rounded up to 17 patients."
            ),
            McqQuestion(
                id = "w4_q39",
                subject = "PSM",
                stem = "Under the National Immunization Schedule in India, at what ages are the two fractional intradermal doses of Inactivated Polio Vaccine (fIPV) administered to an infant?",
                options = listOf(
                    "At birth and 6 weeks",
                    "6 weeks and 14 weeks",
                    "10 weeks and 14 weeks",
                    "9 months and 16 months"
                ),
                correctIndex = 1,
                explanation = "Under India's NIS, two fractional intradermal doses (0.1 mL) of fIPV are given at 6 weeks and 14 weeks (alongside a third dose at 9 months in updated schedules, with 6 & 14 weeks being the primary two-dose schedule)."
            ),

            // ==================== FORENSIC MEDICINE & TOXICOLOGY (Q40 - Q50) ====================
            McqQuestion(
                id = "w4_q40",
                subject = "Forensic Medicine",
                stem = "At a homicide scene, the victim's right hand is found tightly gripping a clump of the assailant's hair and torn shirt buttons immediately after death, even though the rest of the body remains completely flaccid. This phenomenon is best explained by:",
                options = listOf(
                    "Primary relaxation",
                    "Early rigor mortis",
                    "Cadaveric spasm (instantaneous rigor)",
                    "Heat stiffening"
                ),
                correctIndex = 2,
                explanation = "Cadaveric spasm occurs instantaneously at the moment of death in a group of muscles contracted just before death (often violent/suicidal/homicidal stress), without passing through primary relaxation."
            ),
            McqQuestion(
                id = "w4_q41",
                subject = "Forensic Medicine",
                stem = "During an autopsy on a body recovered from a river, which finding provides the most reliable laboratory evidence of antemortem drowning?",
                options = listOf(
                    "Washerwoman's hands and feet",
                    "Cutis anserina (gooseflesh)",
                    "Matching diatoms in femoral bone marrow and water sample",
                    "Presence of water in the stomach"
                ),
                correctIndex = 2,
                explanation = "Diatoms enter pulmonary capillaries during antemortem respiration in water and reach distant organs like femoral bone marrow or kidney. Matching marrow diatoms with drowning water confirms antemortem drowning; washerwoman's skin only proves submersion."
            ),
            McqQuestion(
                id = "w4_q42",
                subject = "Forensic Medicine",
                stem = "A postmortem examination of a deceased adult shows an oblique, non-continuous ligature mark high in the neck above the thyroid cartilage, pale glistening subcutaneous tissue beneath the mark, and salivary dribbling from the angle of the mouth. These findings strongly point toward:",
                options = listOf(
                    "Ligature strangulation",
                    "Manual throttling",
                    "Hanging",
                    "Smothering"
                ),
                correctIndex = 2,
                explanation = "An oblique, incomplete ligature mark situated high above the thyroid cartilage with a salivary dribble mark at the angle of the mouth (antemortem sign) is classic for hanging, unlike horizontal continuous marks below the thyroid in ligature strangulation."
            ),
            McqQuestion(
                id = "w4_q43",
                subject = "Forensic Medicine",
                stem = "A 32-year-old agricultural worker is brought to the emergency room with pinpoint pupils, profuse bronchorrhea, lacrimation, fasciculations, and a garlic-like odor on his breath. After securing the airway and giving atropine, which agent reverses nicotinic neuromuscular blockade by regenerating acetylcholinesterase?",
                options = listOf(
                    "Flumazenil",
                    "Pralidoxime (2-PAM)",
                    "Physostigmine",
                    "Naloxone"
                ),
                correctIndex = 1,
                explanation = "Organophosphate poisoning causes muscarinic and nicotinic excess. Atropine blocks muscarinic effects, while pralidoxime (2-PAM) reactivates phosphorylated acetylcholinesterase before 'aging' occurs, reversing nicotinic weakness."
            ),
            McqQuestion(
                id = "w4_q44",
                subject = "Forensic Medicine",
                stem = "A worker from a battery-recycling unit presents with colicky abdominal pain, wrist drop, microcytic anemia with basophilic stippling of RBCs, and a bluish-black line along the gingival margin. Which antidote is indicated in severe encephalopathy?",
                options = listOf(
                    "Dimercaprol (BAL) followed by CaNa2-EDTA",
                    "N-acetylcysteine",
                    "Desferrioxamine",
                    "Methylene blue"
                ),
                correctIndex = 0,
                explanation = "Chronic lead poisoning (plumbism) causes Burtonian gingival line, basophilic stippling, and wrist drop. Severe lead encephalopathy is treated with BAL + CaNa2-EDTA (BAL started first to prevent worsening brain lead levels)."
            ),
            McqQuestion(
                id = "w4_q45",
                subject = "Forensic Medicine",
                stem = "A young man brought from a rave party is delirious, picking at imaginary objects in the air, with markedly dilated unreactive pupils, flushed dry skin, hyperthermia, and absent bowel sounds ('blind as a bat, mad as a hatter, red as a beet, hot as a hare, dry as a bone'). Which drug is the specific antidote?",
                options = listOf(
                    "Neostigmine",
                    "Physostigmine",
                    "Pilocarpine",
                    "Fomepizole"
                ),
                correctIndex = 1,
                explanation = "Datura (anticholinergic) toxicity produces central and peripheral anticholinergic toxidrome. Physostigmine is a tertiary amine cholinesterase inhibitor that crosses the blood-brain barrier to reverse both central delirium and peripheral signs (unlike neostigmine)."
            ),
            McqQuestion(
                id = "w4_q46",
                subject = "Forensic Medicine",
                stem = "According to Haase's rule used in forensic obstetrics, a fetus measuring 35 cm in crown-heel length corresponds to which gestational age?",
                options = listOf(
                    "5 months",
                    "6 months",
                    "7 months",
                    "8 months"
                ),
                correctIndex = 2,
                explanation = "Rule of Haase: for the first 5 lunar months, length (cm) = months squared (e.g., 5 mo = 25 cm). Beyond 5 months, length (cm) = months x 5. Thus 35 cm / 5 = 7 lunar months."
            ),
            McqQuestion(
                id = "w4_q47",
                subject = "Forensic Medicine",
                stem = "During an autopsy of a suspected chronic poisoning case, transverse white opaque bands are noted across the fingernails, accompanied by hyperkeratosis of the palms and soles ('raindrop' skin pigmentation). Which heavy metal is responsible?",
                options = listOf(
                    "Mercury",
                    "Arsenic",
                    "Thallium",
                    "Copper"
                ),
                correctIndex = 1,
                explanation = "Aldrich-Mees' lines (transverse white nail bands), raindrop hyperpigmentation, and palmar-plantar hyperkeratosis are classic features of chronic arsenic poisoning."
            ),
            McqQuestion(
                id = "w4_q48",
                subject = "Forensic Medicine",
                stem = "In a neonate found dead shortly after delivery, the forensic pathologist removes the lungs and stomach and places them in water during autopsy. Both the lungs and stomach float on water (positive Breslau's second life test). Which factor can produce a false-positive floating lung test?",
                options = listOf(
                    "Atelectasis neonatorum",
                    "Putrefactive gas formation or vigorous artificial resuscitation",
                    "Congenital pneumonia",
                    "Pleural effusion"
                ),
                correctIndex = 1,
                explanation = "Hydrostatic lung flotation indicates aeration (live birth), but putrefaction gases or mouth-to-mouth resuscitation can cause false-positive flotation in stillborn infants."
            ),
            McqQuestion(
                id = "w4_q49",
                subject = "Forensic Medicine",
                stem = "A patient with severe chest trauma is conscious and lucid in the ambulance, believes he is about to die, and gives a statement naming his attacker to the treating doctor without taking an oath. Under Indian law, is this dying declaration admissible if the patient survives?",
                options = listOf(
                    "Yes, it remains admissible as a dying declaration regardless of survival",
                    "No, it cannot be used as a dying declaration if the declarant survives, though it may serve as corroborative evidence",
                    "No, because a doctor cannot record a dying declaration",
                    "No, because it was not recorded on oath"
                ),
                correctIndex = 1,
                explanation = "Under Section 32(1) of the Indian Evidence Act / Section 26(a) BSA, a dying declaration is valid without oath and can be recorded by a doctor, but it is admissible as a dying declaration ONLY if the person dies; if they survive, it can only corroborate their testimony."
            ),
            McqQuestion(
                id = "w4_q50",
                subject = "Forensic Medicine",
                stem = "Gustafson's method is widely utilized in forensic odontology primarily to estimate which parameter in adults over 21 years of age?",
                options = listOf(
                    "Sex determination from canine index",
                    "Age estimation from six regressive dental changes",
                    "Blood group from dental pulp",
                    "Time since death from enamel fluorescence"
                ),
                correctIndex = 1,
                explanation = "Gustafson's method estimates adult age using 6 regressive tooth changes: Attrition, Periodontosis, Secondary dentin deposition, Cementum apposition, Root resorption, and Root transparency (most reliable)."
            )
        )
    )
}
