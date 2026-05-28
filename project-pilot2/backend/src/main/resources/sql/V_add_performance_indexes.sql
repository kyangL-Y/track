-- Performance indexes for AI assistant queries
-- Covers N+1 elimination and report aggregation patterns

CREATE INDEX IF NOT EXISTS idx_tasks_proj_status_due ON tasks(deleted, project_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_tasks_status_updated ON tasks(deleted, status, updated_at);
CREATE INDEX IF NOT EXISTS idx_tasks_assignee_status ON tasks(deleted, assignee_id, status);
CREATE INDEX IF NOT EXISTS idx_projects_updated ON projects(deleted, updated_at);
CREATE INDEX IF NOT EXISTS idx_projects_client_status ON projects(deleted, client_id, status);
CREATE INDEX IF NOT EXISTS idx_clients_created ON clients(deleted, created_at);
CREATE INDEX IF NOT EXISTS idx_quotes_created ON quotes(deleted, created_at);
CREATE INDEX IF NOT EXISTS idx_ai_conv_session_time ON ai_conversations(user_id, session_id, created_at);
