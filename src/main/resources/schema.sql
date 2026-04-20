-- Create schema if not exists
CREATE SCHEMA IF NOT EXISTS to_do;

-- Create tasks table
CREATE TABLE IF NOT EXISTS to_do.tasks (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create index for better performance
CREATE INDEX IF NOT EXISTS idx_tasks_status ON to_do.tasks(status);
CREATE INDEX IF NOT EXISTS idx_tasks_created_at ON to_do.tasks(created_at);

-- Insert sample data
INSERT INTO to_do.tasks (title, description, status) VALUES
('First task', 'This is a sample task for testing', 'PENDING'),
('Second task', 'Another task to test the application', 'IN_PROGRESS'),
('Third task', 'Completed task for demonstration', 'COMPLETED');
