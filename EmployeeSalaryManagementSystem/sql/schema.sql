-- MySQL setup. The program also creates the table itself if it is missing.
CREATE DATABASE IF NOT EXISTS payroll;
USE payroll;
CREATE TABLE IF NOT EXISTS employees (
    id           INT PRIMARY KEY,
    type         VARCHAR(10)   NOT NULL,
    name         VARCHAR(40)   NOT NULL,
    department   VARCHAR(30)   NOT NULL,
    designation  VARCHAR(30)   NOT NULL,
    basic_salary DECIMAL(12,2) NOT NULL
);
