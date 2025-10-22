-- DDL for schema dpai (PostgreSQL)
CREATE SCHEMA IF NOT EXISTS dpai;

SET search_path = dpai;

-- Users table
CREATE TABLE IF NOT EXISTS users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  username VARCHAR(100) NOT NULL UNIQUE,
  password VARCHAR(200) NOT NULL,
  email VARCHAR(255),
  enabled BOOLEAN NOT NULL DEFAULT true,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);

-- Roles table
CREATE TABLE IF NOT EXISTS roles (
  role_name VARCHAR(50) PRIMARY KEY
);

-- User roles mapping
CREATE TABLE IF NOT EXISTS user_roles (
  user_id UUID REFERENCES users(id) ON DELETE CASCADE,
  role_name VARCHAR(50) REFERENCES roles(role_name) ON DELETE CASCADE,
  PRIMARY KEY (user_id, role_name)
);

-- Refresh tokens
CREATE TABLE IF NOT EXISTS refresh_tokens (
  token VARCHAR(500) PRIMARY KEY,
  user_id UUID REFERENCES users(id) ON DELETE CASCADE,
  expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);



-- Projects table
CREATE TABLE IF NOT EXISTS projects (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(200) NOT NULL UNIQUE,
  description TEXT,
  created_by UUID REFERENCES users(id) ON DELETE SET NULL,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);


CREATE TABLE dpai.project_members (
    project_id UUID NOT NULL,
    user_id UUID NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (project_id, user_id),
    FOREIGN KEY (project_id) REFERENCES dpai.projects(id),
    FOREIGN KEY (user_id) REFERENCES dpai.users(id)
);


-- Sample roles
INSERT INTO roles (role_name) VALUES ('ROLE_USER') ON CONFLICT DO NOTHING;
INSERT INTO roles (role_name) VALUES ('ROLE_ADMIN') ON CONFLICT DO NOTHING;
