-- Add role column to users table for ADMIN / USER
-- Run against existing xiangqi database

USE xiangqi;

ALTER TABLE users
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' AFTER password;

-- Optional: promote an existing user to ADMIN (uncomment and set username)
-- UPDATE users SET role = 'ADMIN' WHERE username = 'your_admin_username';
