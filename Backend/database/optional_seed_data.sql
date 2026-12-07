-- =====================================================================
-- Restraint Obsession - Optional Demonstration Seed Data Script
-- =====================================================================
-- IMPORTANT:
-- This script is strictly optional. It populates realistic sample data
-- for college demonstration, evaluation, and presentation purposes.
-- 
-- Prerequisites:
-- 1. `setup_first_admin.sql` has been run (so user_id = 1 exists as ADMIN).
-- =====================================================================

USE `restraint_obsession`;

-- 1. SEED ADDICTION TYPES
INSERT INTO `addiction_types` (
    `addiction_id`,
    `addiction_name`,
    `short_description`,
    `full_description`,
    `symptoms`,
    `causes`,
    `prevention_tips`,
    `image_path`,
    `status`,
    `created_by`,
    `created_at`,
    `updated_at`
) VALUES 
(1, 'Alcohol Use Disorder (AUD)',
 'A chronic relapsing brain disorder characterized by compulsive alcohol use and loss of control over intake.',
 'Alcohol Use Disorder ranges from mild to severe dependence. Prolonged alcohol misuse alters brain neurotransmitters including GABA and glutamate, creating tolerance and physical dependence. Over time, consumption damages the liver, cardiovascular system, and cognitive function.',
 'Intense cravings, inability to limit drinking, tolerance requiring higher amounts, irritability, tremors or sweating during withdrawal, neglecting professional responsibilities.',
 'Genetic predisposition, environmental exposure, high stress levels, concurrent mental health disorders such as depression or anxiety.',
 'Establish strict alcohol-free boundaries, avoid social triggers and high-risk environments, practice stress reduction methods, engage with peer support groups.',
 'https://images.unsplash.com/photo-1510812431401-41d2bd2722f3?w=800&auto=format&fit=crop&q=80',
 'ACTIVE', 1, NOW(), NOW()),

(2, 'Nicotine & Tobacco Dependence',
 'Physical and psychological addiction to tobacco products, cigarettes, and electronic nicotine delivery systems.',
 'Nicotine is a potent psychoactive stimulant that triggers rapid dopamine release in the brain reward pathways. Repeated use creates rapid tolerance and uncomfortable withdrawal symptoms upon cessation including severe cravings, mood swings, and insomnia.',
 'Compulsive urges to smoke or vape, withdrawal irritability, difficulty concentrating without nicotine, continued use despite cough, shortness of breath, or oral health issues.',
 'Peer social normalization, accessibility, genetic vulnerability to nicotine receptor binding, routine association with stress relief or work breaks.',
 'Use nicotine replacement therapies under guidance, practice deep breathing exercises during cravings, change daily morning routines, track smoke-free days.',
 'https://images.unsplash.com/photo-1527661591475-527312dd65f5?w=800&auto=format&fit=crop&q=80',
 'ACTIVE', 1, NOW(), NOW()),

(3, 'Prescription Drug & Opioid Misuse',
 'Misuse of pain relievers, sedatives, or stimulants leading to physical dependence and tolerance.',
 'Prescription medications like opioids, benzodiazepines, and stimulants provide therapeutic benefits when strictly monitored, but misuse alters neural pain and reward circuits, causing rapid physical dependence and life-threatening respiratory depression risks.',
 'Taking medications in higher doses than prescribed, doctor shopping, intense mood fluctuations, drowsy or confused behavior, isolation from family.',
 'Chronic pain management without multidisciplinary care, previous trauma, untreated mental distress, easy access in home medicine cabinets.',
 'Store prescription drugs securely, adhere strictly to doctor prescriptions, never share medication, consult medical professionals for non-opioid pain strategies.',
 'https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=800&auto=format&fit=crop&q=80',
 'ACTIVE', 1, NOW(), NOW()),

(4, 'Digital & Gaming Addiction',
 'Excessive and uncontrolled engagement with video games, social networks, or smartphones disrupting daily functioning.',
 'Digital addiction involves repetitive behaviors that stimulate reward circuits via variable reward loops, leading to compromised sleep, academic/career deterioration, and social withdrawal.',
 'Preoccupation with screens, lying about time spent online, irritability when disconnected, neglected sleep hygiene, declining school or job performance.',
 'Escapism from real-world distress, lack of offline social fulfillment, gamification mechanics designed to trigger dopamine spikes.',
 'Implement device-free zones (e.g., dining table and bedroom), set screen limits using digital wellbeing apps, cultivate offline hobbies and outdoor sports.',
 'https://images.unsplash.com/photo-1542751371-adc38448a05e?w=800&auto=format&fit=crop&q=80',
 'ACTIVE', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE `addiction_name` = VALUES(`addiction_name`);

-- 2. SEED AWARENESS ARTICLES
INSERT INTO `awareness_articles` (
    `article_id`,
    `title`,
    `category`,
    `summary`,
    `content`,
    `featured_image`,
    `author_id`,
    `status`,
    `published_at`,
    `created_at`,
    `updated_at`
) VALUES
(1, 'Understanding Withdrawal: What Happens in the Brain and Body',
 'Recovery Tips',
 'A compassionate scientific guide to navigating the physical and psychological stages of substance withdrawal safely.',
 'Withdrawal is the body\'s natural neurochemical recalibration process following the cessation of a substance it has adapted to. When dependency develops, the brain downregulates natural neurotransmitters in compensation.

During early cessation, the brain experiences an imbalance, manifesting as physical tremors, autonomic hyperactivity, insomnia, and intense cravings. 

Key safety principles during withdrawal:
1. Seek professional medical supervision: Substances such as alcohol and benzodiazepines require medically managed detox due to potential seizure risks.
2. Maintain hydration and nutritional replenishment: Vitamin deficiencies (especially B-complex) are common during substance misuse.
3. Establish a calm, supportive recovery environment: Minimize sensory overload and stress triggers.
4. Remember that acute withdrawal is temporary: Physical symptoms typically peak within 48 to 72 hours and subside gradually.',
 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800&auto=format&fit=crop&q=80',
 1, 'PUBLISHED', NOW(), NOW(), NOW()),

(2, 'The 5 Stages of Change in Addiction Recovery',
 'Mental Health',
 'Discover the Prochaska and DiClemente transtheoretical model of recovery and identify where you are on your healing path.',
 'Recovery is rarely a straight line; it is a progressive journey of self-discovery that unfolds in predictable stages:

Stage 1: Pre-contemplation
At this point, an individual does not yet recognize that a behavior is problematic. Defensiveness and rationalization are common.

Stage 2: Contemplation
Awareness emerges. The person acknowledges pros and cons of substance use, weighing the cost of addiction against the fear of change.

Stage 3: Preparation
Decisive commitment forms. The person gathers information, researches support groups, reaches out to counselors, or sets a target date.

Stage 4: Action
Active steps are taken: attending therapy sessions, eliminating triggers, changing routines, and building sober relationships.

Stage 5: Maintenance & Relapse Prevention
Consolidating healthy habits and learning resilience. If a lapse occurs, it is viewed as an opportunity to reinforce coping skills rather than failure.',
 'https://images.unsplash.com/photo-1499209974431-9dddcece7f88?w=800&auto=format&fit=crop&q=80',
 1, 'PUBLISHED', NOW(), NOW(), NOW()),

(3, 'Urge Surfing: Riding the Wave of Cravings Without Giving In',
 'Coping Mechanisms',
 'Learn an evidence-based mindfulness technique pioneered by Dr. Alan Marlatt to conquer intense addictive impulses.',
 'Cravings in recovery are often experienced like massive tidal waves. Instinctively, individuals either fight the urge or surrender to it. Dr. Alan Marlatt developed "Urge Surfing" based on the physiological reality that cravings rarely last longer than 15 to 30 minutes if not fed.

How to practice Urge Surfing:
1. Notice the trigger: When a craving strikes, stop and acknowledge it without self-judgment. Name it: "I am experiencing an urge right now."
2. Scan physical sensations: Where is the sensation located in your body? Is your jaw clenched? Is there tightness in your chest or stomach?
3. Focus on breath: Breathe deeply and smoothly into the area of tension. Imagine your breath soothing the discomfort.
4. Watch the urge peak and dissipate: Visualize yourself on a surfboard riding the crest of the wave. The peak will subside naturally.

With consistent practice, the neural circuits connecting triggers to compulsive behaviors weaken substantially.',
 'https://images.unsplash.com/photo-1474418397713-7ede21d49118?w=800&auto=format&fit=crop&q=80',
 1, 'PUBLISHED', NOW(), NOW(), NOW())
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`);

-- 3. SEED SUPPORT GROUPS
INSERT INTO `support_groups` (
    `group_id`,
    `group_name`,
    `category`,
    `description`,
    `created_by`,
    `meeting_type`,
    `meeting_details`,
    `max_members`,
    `status`,
    `created_at`,
    `updated_at`
) VALUES
(1, 'Alcohol Recovery & Daily Sobriety Circle',
 'Alcohol Support',
 'A compassionate, confidential peer group focusing on 24-hour sobriety, shared accountability, and practical coping tools for daily living.',
 1, 'ONLINE', 'Every Monday & Thursday, 7:00 PM IST via Secure Video Link', 30, 'ACTIVE', NOW(), NOW()),

(2, 'Young Adults Digital Wellbeing & Screen Detox',
 'Digital Detox & Gaming',
 'Designed for students and young professionals seeking to regain focus, master screen balance, and rebuild offline passions.',
 1, 'HYBRID', 'Every Saturday 5:30 PM IST (Online & Community Wellness Hall)', 25, 'ACTIVE', NOW(), NOW()),

(3, 'Substance-Free Living & Relapse Prevention',
 'Substance Recovery',
 'Dedicated to individuals with 30+ days in recovery aiming to deepen their resilience, identify subtle triggers, and navigate career and relationships.',
 1, 'ONLINE', 'Every Wednesday 8:00 PM IST via Google Meet', 25, 'ACTIVE', NOW(), NOW()),

(4, 'Loved Ones & Family Healing Circle',
 'Family & Loved Ones',
 'Support and educational guidance for parents, spouses, and friends of individuals battling addiction. Learn healthy boundaries and self-care.',
 1, 'ONLINE', 'Every Sunday 10:30 AM IST via Zoom', 35, 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE `group_name` = VALUES(`group_name`);

-- 4. SEED REHABILITATION CENTERS
INSERT INTO `rehabilitation_centers` (
    `center_id`,
    `center_name`,
    `description`,
    `address`,
    `city`,
    `state`,
    `pincode`,
    `phone`,
    `email`,
    `website`,
    `services`,
    `image_path`,
    `created_by`,
    `status`,
    `created_at`,
    `updated_at`
) VALUES
(1, 'Hope Horizon De-Addiction & Wellness Center',
 'A premier multidisciplinary inpatient and outpatient recovery retreat offering 24/7 medical detoxification, cognitive behavioral therapy, and holistic wellness programs.',
 '45 Green Valley Road, Near Bannerghatta National Park',
 'Bengaluru', 'Karnataka', '560083',
 '+91 80 2345 6789', 'admissions@hopehorizon.org', 'https://hopehorizon.example.org',
 'Medical Detox, Inpatient Rehab, Dual Diagnosis, CBT Therapy, Yoga & Meditation, Family Counseling',
 'https://images.unsplash.com/photo-1519494026892-80bbd2d6fd0d?w=800&auto=format&fit=crop&q=80',
 1, 'ACTIVE', NOW(), NOW()),

(2, 'Serenity Pathways Recovery Clinic',
 'Compassionate outpatient addiction clinic providing individual counseling, medication-assisted recovery (MAT), relapse prevention workshops, and psychiatric evaluations.',
 '12 Coast View Boulevard, Adyar',
 'Chennai', 'Tamil Nadu', '600020',
 '+91 44 9876 5432', 'support@serenitypathways.in', 'https://serenitypathways.example.in',
 'Outpatient Counseling, Psychiatric Assessment, Relapse Prevention, Smoking Cessation, Support Groups',
 'https://images.unsplash.com/photo-1586773860418-d37222d8fce3?w=800&auto=format&fit=crop&q=80',
 1, 'ACTIVE', NOW(), NOW()),

(3, 'Nirvana Residential Rehabilitation Haven',
 'A peaceful residential sanctuary dedicated to long-term addiction recovery, emotional rehabilitation, nutritional restoration, and vocational reintegration.',
 '88 Lakeview Retreat Road, Powai',
 'Mumbai', 'Maharashtra', '400076',
 '+91 22 8765 4321', 'care@nirvanarehab.org', 'https://nirvanarehab.example.org',
 'Long-Term Residential Care, Detoxification, Group Therapy, Art Therapy, Aftercare Programs',
 'https://images.unsplash.com/photo-1538108149393-fbbd81895907?w=800&auto=format&fit=crop&q=80',
 1, 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE `center_name` = VALUES(`center_name`);
