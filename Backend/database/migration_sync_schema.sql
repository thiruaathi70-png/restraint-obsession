-- =====================================================================
-- Restraint Obsession - Non-Destructive Schema Sync Migration Script
-- =====================================================================
-- Purpose:
--   Safely adds missing tables and columns required by existing Java DAOs
--   without dropping tables or deleting/modifying existing data.
--   Compatible with MySQL 5.7 / 8.x (Railway) and MariaDB 10.4+ (XAMPP).
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. MISSING TABLES REQUIRED BY APPLICATION DAOs
-- ---------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `awareness_articles` (
  `article_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `title` varchar(255) NOT NULL,
  `category` varchar(100) NOT NULL,
  `tags` varchar(255) DEFAULT NULL,
  `summary` text DEFAULT NULL,
  `content` longtext NOT NULL,
  `featured_image` varchar(500) DEFAULT NULL,
  `reading_time` varchar(50) DEFAULT '5 min read',
  `author_id` bigint(20) DEFAULT NULL,
  `status` enum('DRAFT','PUBLISHED','ARCHIVED') NOT NULL DEFAULT 'PUBLISHED',
  `published_at` datetime DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`article_id`),
  KEY `idx_articles_status` (`status`),
  KEY `idx_articles_category` (`category`),
  CONSTRAINT `fk_article_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `success_stories` (
  `story_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) DEFAULT NULL,
  `author_display_name` varchar(150) NOT NULL,
  `addiction_focus` varchar(150) NOT NULL,
  `recovery_milestone` varchar(150) DEFAULT NULL,
  `title` varchar(255) NOT NULL,
  `story_summary` text DEFAULT NULL,
  `story_content` longtext NOT NULL,
  `status` enum('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
  `moderated_by` bigint(20) DEFAULT NULL,
  `moderated_at` datetime DEFAULT NULL,
  `moderation_notes` text DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`story_id`),
  KEY `idx_stories_status` (`status`),
  KEY `idx_stories_user` (`user_id`),
  CONSTRAINT `fk_story_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_story_moderator` FOREIGN KEY (`moderated_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `groups` (
  `group_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `group_name` varchar(200) NOT NULL,
  `group_description` text DEFAULT NULL,
  `group_image` varchar(500) DEFAULT NULL,
  `category` varchar(100) DEFAULT 'General Recovery',
  `created_by` bigint(20) NOT NULL,
  `assigned_counselor_id` bigint(20) DEFAULT NULL,
  `visibility` enum('PUBLIC','PRIVATE') NOT NULL DEFAULT 'PUBLIC',
  `join_approval_required` tinyint(1) NOT NULL DEFAULT 0,
  `group_status` enum('ACTIVE','INACTIVE','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`group_id`),
  KEY `idx_groups_status` (`group_status`),
  KEY `idx_groups_counselor` (`assigned_counselor_id`),
  CONSTRAINT `fk_group_creator` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_group_counselor` FOREIGN KEY (`assigned_counselor_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `group_members` (
  `membership_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `group_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `member_role` enum('ADMIN','COUNSELOR','MEMBER') NOT NULL DEFAULT 'MEMBER',
  `membership_status` enum('ACTIVE','LEFT','REMOVED','PENDING') NOT NULL DEFAULT 'ACTIVE',
  `joined_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`membership_id`),
  UNIQUE KEY `uq_group_member` (`group_id`,`user_id`),
  KEY `idx_gm_user` (`user_id`),
  CONSTRAINT `fk_gm_group` FOREIGN KEY (`group_id`) REFERENCES `groups` (`group_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_gm_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `group_join_requests` (
  `request_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `group_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `request_status` enum('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
  `requested_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `reviewed_by` bigint(20) DEFAULT NULL,
  `reviewed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`request_id`),
  UNIQUE KEY `uq_gjr_group_user` (`group_id`,`user_id`),
  KEY `idx_gjr_status` (`request_status`),
  CONSTRAINT `fk_gjr_group` FOREIGN KEY (`group_id`) REFERENCES `groups` (`group_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_gjr_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_gjr_reviewer` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `group_messages` (
  `message_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `group_id` bigint(20) NOT NULL,
  `sender_id` bigint(20) NOT NULL,
  `message_content` text NOT NULL,
  `message_type` varchar(30) NOT NULL DEFAULT 'TEXT',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`message_id`),
  KEY `idx_gmsg_group_created` (`group_id`,`created_at`),
  CONSTRAINT `fk_gmsg_group` FOREIGN KEY (`group_id`) REFERENCES `groups` (`group_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_gmsg_sender` FOREIGN KEY (`sender_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `counselor_availability` (
  `availability_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `counselor_id` bigint(20) NOT NULL,
  `day_of_week` enum('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY') NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  `session_duration_minutes` int(11) NOT NULL DEFAULT 60,
  `is_available` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`availability_id`),
  KEY `idx_ca_counselor_day` (`counselor_id`,`day_of_week`),
  CONSTRAINT `fk_ca_counselor` FOREIGN KEY (`counselor_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `counseling_slot_locks` (
  `lock_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `counselor_id` bigint(20) NOT NULL,
  `slot_start` datetime NOT NULL,
  `slot_end` datetime NOT NULL,
  `counseling_request_id` bigint(20) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`lock_id`),
  KEY `idx_csl_counselor_slot` (`counselor_id`,`slot_start`,`slot_end`),
  KEY `idx_csl_request` (`counseling_request_id`),
  CONSTRAINT `fk_csl_counselor` FOREIGN KEY (`counselor_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_csl_request` FOREIGN KEY (`counseling_request_id`) REFERENCES `counseling_requests` (`counseling_request_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `member_counselor_assignments` (
  `assignment_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `member_id` bigint(20) NOT NULL,
  `counselor_id` bigint(20) NOT NULL,
  `assigned_by` bigint(20) DEFAULT NULL,
  `assignment_type` varchar(30) NOT NULL DEFAULT 'AUTO',
  `status` enum('ACTIVE','REASSIGNED','UNASSIGNED','ENDED') NOT NULL DEFAULT 'ACTIVE',
  `notes` text DEFAULT NULL,
  `assigned_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `ended_at` datetime DEFAULT NULL,
  PRIMARY KEY (`assignment_id`),
  KEY `idx_mca_member_status` (`member_id`,`status`),
  KEY `idx_mca_counselor_status` (`counselor_id`,`status`),
  CONSTRAINT `fk_mca_member` FOREIGN KEY (`member_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_mca_counselor` FOREIGN KEY (`counselor_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_mca_admin` FOREIGN KEY (`assigned_by`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `counseling_appointments` (
  `appointment_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `member_id` bigint(20) NOT NULL,
  `counselor_id` bigint(20) DEFAULT NULL,
  `appointment_date` date NOT NULL,
  `appointment_time` time NOT NULL,
  `counseling_type` varchar(50) NOT NULL DEFAULT 'ONLINE',
  `reason` text DEFAULT NULL,
  `meeting_link` varchar(500) DEFAULT NULL,
  `counselor_notes` text DEFAULT NULL,
  `status` varchar(30) NOT NULL DEFAULT 'PENDING',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`appointment_id`),
  KEY `idx_appt_member` (`member_id`),
  KEY `idx_appt_counselor` (`counselor_id`),
  CONSTRAINT `fk_appt_member` FOREIGN KEY (`member_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_appt_counselor` FOREIGN KEY (`counselor_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `appointment_comments` (
  `comment_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `appointment_id` bigint(20) NOT NULL,
  `sender_id` bigint(20) NOT NULL,
  `comment_text` text NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`comment_id`),
  KEY `idx_ac_appt` (`appointment_id`),
  CONSTRAINT `fk_ac_appt` FOREIGN KEY (`appointment_id`) REFERENCES `counseling_appointments` (`appointment_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ac_sender` FOREIGN KEY (`sender_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2. SAFE IDEMPOTENT COLUMN ADDITIONS FOR EXISTING TABLES
-- ---------------------------------------------------------------------

DROP PROCEDURE IF EXISTS `ro_add_col_if_missing`;
DELIMITER $$
CREATE PROCEDURE `ro_add_col_if_missing`(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- member_profiles location columns
CALL ro_add_col_if_missing('member_profiles', 'state', 'varchar(100) DEFAULT NULL');
CALL ro_add_col_if_missing('member_profiles', 'district', 'varchar(100) DEFAULT NULL');
CALL ro_add_col_if_missing('member_profiles', 'city', 'varchar(100) DEFAULT NULL');
CALL ro_add_col_if_missing('member_profiles', 'area', 'varchar(150) DEFAULT NULL');
CALL ro_add_col_if_missing('member_profiles', 'pincode', 'varchar(15) DEFAULT NULL');
CALL ro_add_col_if_missing('member_profiles', 'latitude', 'decimal(10,7) DEFAULT NULL');
CALL ro_add_col_if_missing('member_profiles', 'longitude', 'decimal(10,7) DEFAULT NULL');

-- rehabilitation_centers extended metadata & location columns
CALL ro_add_col_if_missing('rehabilitation_centers', 'district', 'varchar(100) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'area', 'varchar(150) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'category', 'varchar(100) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'latitude', 'decimal(10,7) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'longitude', 'decimal(10,7) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'contact_person', 'varchar(150) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'facilities', 'text DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'treatment_programs', 'text DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'image_url', 'varchar(500) DEFAULT NULL');
CALL ro_add_col_if_missing('rehabilitation_centers', 'gallery_images', 'text DEFAULT NULL');

-- notifications linking columns
CALL ro_add_col_if_missing('notifications', 'related_id', 'bigint(20) DEFAULT NULL');
CALL ro_add_col_if_missing('notifications', 'related_group_id', 'bigint(20) DEFAULT NULL');
CALL ro_add_col_if_missing('notifications', 'related_request_id', 'bigint(20) DEFAULT NULL');
CALL ro_add_col_if_missing('notifications', 'action_url', 'varchar(500) DEFAULT NULL');

-- discussions & comments Q&A columns
CALL ro_add_col_if_missing('discussions', 'category', 'varchar(100) DEFAULT ''General Recovery''');
CALL ro_add_col_if_missing('discussions', 'visibility_scope', 'enum(''PUBLIC'',''PRIVATE'') NOT NULL DEFAULT ''PUBLIC''');
CALL ro_add_col_if_missing('discussions', 'assigned_counselor_id', 'bigint(20) DEFAULT NULL');
CALL ro_add_col_if_missing('discussions', 'answered_by', 'bigint(20) DEFAULT NULL');
CALL ro_add_col_if_missing('discussions', 'answered_at', 'datetime DEFAULT NULL');
ALTER TABLE `discussions` MODIFY COLUMN `status` varchar(30) NOT NULL DEFAULT 'OPEN';
CALL ro_add_col_if_missing('discussion_comments', 'is_official_answer', 'tinyint(1) NOT NULL DEFAULT 0');

-- counseling_requests session lifecycle columns
CALL ro_add_col_if_missing('counseling_requests', 'consultation_type', 'varchar(30) NOT NULL DEFAULT ''VIDEO''');
CALL ro_add_col_if_missing('counseling_requests', 'accepted_at', 'datetime DEFAULT NULL');
CALL ro_add_col_if_missing('counseling_requests', 'rejected_at', 'datetime DEFAULT NULL');
CALL ro_add_col_if_missing('counseling_requests', 'session_id', 'varchar(100) DEFAULT NULL');
CALL ro_add_col_if_missing('counseling_requests', 'session_status', 'varchar(30) NOT NULL DEFAULT ''NOT_STARTED''');
CALL ro_add_col_if_missing('counseling_requests', 'session_started_at', 'datetime DEFAULT NULL');
CALL ro_add_col_if_missing('counseling_requests', 'session_ended_at', 'datetime DEFAULT NULL');

DROP PROCEDURE IF EXISTS `ro_add_col_if_missing`;
