-- =====================================================================
-- Restraint Obsession - First Administrator Account Setup Script
-- =====================================================================
-- This script creates the initial administrator user account in `restraint_obsession`.
-- Password hash is salted and generated using standard BCrypt (10 rounds).
-- 
-- Credentials:
--   Email:    admin@restraintobsession.org
--   Password: Admin@123
--   Role:     ADMIN
--   Status:   ACTIVE
-- =====================================================================

USE `restraint_obsession`;

INSERT INTO `users` (
    `full_name`,
    `email`,
    `phone`,
    `password`,
    `role`,
    `account_status`,
    `created_at`,
    `updated_at`
) VALUES (
    'System Administrator',
    'admin@restraintobsession.org',
    '9876543210',
    '$2a$10$HYmuuHloP/SKUCx5RtTdKO9mMOygua2v3e9RJbpph6zO1A6xfFXgW',
    'ADMIN',
    'ACTIVE',
    NOW(),
    NOW()
) ON DUPLICATE KEY UPDATE
    `password` = VALUES(`password`),
    `account_status` = 'ACTIVE';

-- Verify creation:
SELECT `user_id`, `full_name`, `email`, `role`, `account_status`, `created_at`
FROM `users`
WHERE `email` = 'admin@restraintobsession.org';
