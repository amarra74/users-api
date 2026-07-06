CREATE DATABASE IF NOT EXISTS test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- La struttura applicativa viene gestita da Flyway in src/main/resources/db/migration.
-- Questo file resta solo per garantire la creazione dello schema quando il container MySQL parte da zero.
