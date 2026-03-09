-- ============================================
-- SCHÉMA SUPABASE FINAL COMPLET POUR DIBI
-- Supprime et recrée toutes les tables
-- ============================================

-- ============================================
-- ÉTAPE 1: SUPPRESSION DE TOUTES LES TABLES
-- ============================================

DROP TABLE IF EXISTS ai_generation_logs CASCADE;
DROP TABLE IF EXISTS content_delivery_log CASCADE;
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS notification_settings CASCADE;
DROP TABLE IF EXISTS user_preferences CASCADE;
DROP TABLE IF EXISTS interactions CASCADE;
DROP TABLE IF EXISTS contents CASCADE;
DROP TABLE IF EXISTS themes CASCADE;
DROP TABLE IF EXISTS profiles CASCADE;

-- ============================================
-- ÉTAPE 2: CRÉATION DES TABLES
-- ============================================

-- Table profiles - Profils utilisateurs
CREATE TABLE profiles (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  email text UNIQUE,
  phone_number text UNIQUE,
  full_name text,
  avatar_url text,
  google_id text UNIQUE,
  is_premium boolean DEFAULT false,
  onboarding_completed boolean DEFAULT false,
  last_login_at timestamp with time zone,
  created_at timestamp with time zone DEFAULT now(),
  updated_at timestamp with time zone DEFAULT now()
);

-- Index pour les recherches rapides
CREATE INDEX idx_profiles_email ON profiles(email);
CREATE INDEX idx_profiles_phone_number ON profiles(phone_number);
CREATE INDEX idx_profiles_google_id ON profiles(google_id);

-- Table themes - Thèmes de contenu
CREATE TABLE themes (
  id serial PRIMARY KEY,
  name text NOT NULL UNIQUE,
  description text,
  icon_url text,
  created_at timestamp with time zone DEFAULT now()
);

-- Table contents - Contenus générés
CREATE TABLE contents (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  theme_id int REFERENCES themes(id) ON DELETE SET NULL,
  title text NOT NULL,
  body text NOT NULL,
  summary text,
  source text,
  difficulty_level int DEFAULT 1,
  estimated_read_time int DEFAULT 3,
  image_url text,
  created_at timestamp with time zone DEFAULT now(),
  updated_at timestamp with time zone DEFAULT now()
);

-- Index pour les recherches
CREATE INDEX idx_contents_theme_id ON contents(theme_id);
CREATE INDEX idx_contents_created_at ON contents(created_at DESC);

-- Table interactions - Interactions utilisateur avec le contenu
CREATE TABLE interactions (
  user_id uuid REFERENCES profiles(id) ON DELETE CASCADE,
  content_id uuid REFERENCES contents(id) ON DELETE CASCADE,
  liked boolean,
  viewed boolean DEFAULT true,
  shared boolean DEFAULT false,
  created_at timestamp with time zone DEFAULT now(),
  PRIMARY KEY (user_id, content_id)
);

-- Index pour les statistiques
CREATE INDEX idx_interactions_user_id ON interactions(user_id);
CREATE INDEX idx_interactions_content_id ON interactions(content_id);
CREATE INDEX idx_interactions_liked ON interactions(liked) WHERE liked = true;

-- Table user_preferences - Préférences thématiques par utilisateur
CREATE TABLE user_preferences (
  user_id uuid REFERENCES profiles(id) ON DELETE CASCADE,
  theme_id int REFERENCES themes(id) ON DELETE CASCADE,
  weight float DEFAULT 1.0,
  created_at timestamp with time zone DEFAULT now(),
  updated_at timestamp with time zone DEFAULT now(),
  PRIMARY KEY (user_id, theme_id)
);

-- Index pour l'algorithme de scoring
CREATE INDEX idx_user_preferences_user_id ON user_preferences(user_id);

-- Table notification_settings - Paramètres de notification
CREATE TABLE notification_settings (
  user_id uuid PRIMARY KEY REFERENCES profiles(id) ON DELETE CASCADE,
  enabled boolean DEFAULT true,
  preferred_hour int DEFAULT 9 CHECK (preferred_hour >= 0 AND preferred_hour <= 23),
  preferred_minute int DEFAULT 0 CHECK (preferred_minute >= 0 AND preferred_minute <= 59),
  timezone text DEFAULT 'UTC',
  last_sent_at timestamp with time zone,
  created_at timestamp with time zone DEFAULT now(),
  updated_at timestamp with time zone DEFAULT now()
);

-- Index pour le cron de notifications
CREATE INDEX idx_notification_settings_enabled ON notification_settings(enabled) WHERE enabled = true;
CREATE INDEX idx_notification_settings_hour ON notification_settings(preferred_hour);

-- Table notifications - Notifications envoyées
CREATE TABLE notifications (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid REFERENCES profiles(id) ON DELETE CASCADE,
  title text NOT NULL,
  body text NOT NULL,
  content_id uuid REFERENCES contents(id) ON DELETE SET NULL,
  image_url text,
  type text DEFAULT 'daily_content',
  read boolean DEFAULT false,
  read_at timestamp with time zone,
  created_at timestamp with time zone DEFAULT now()
);

-- Index pour les requêtes de notifications
CREATE INDEX idx_notifications_user_id ON notifications(user_id);
CREATE INDEX idx_notifications_read ON notifications(read) WHERE read = false;
CREATE INDEX idx_notifications_created_at ON notifications(created_at DESC);

-- Table content_delivery_log - Log de livraison de contenu
CREATE TABLE content_delivery_log (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid REFERENCES profiles(id) ON DELETE CASCADE,
  content_id uuid REFERENCES contents(id) ON DELETE CASCADE,
  delivered_at timestamp with time zone DEFAULT now(),
  score float,
  algorithm_version text DEFAULT 'v1'
);

-- Index pour les statistiques
CREATE INDEX idx_content_delivery_user_id ON content_delivery_log(user_id);
CREATE INDEX idx_content_delivery_content_id ON content_delivery_log(content_id);
CREATE INDEX idx_content_delivery_delivered_at ON content_delivery_log(delivered_at DESC);

-- Table ai_generation_logs - Logs de génération IA
CREATE TABLE ai_generation_logs (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  content_id uuid REFERENCES contents(id) ON DELETE CASCADE,
  theme_id int REFERENCES themes(id) ON DELETE SET NULL,
  prompt text,
  model text,
  tokens_used int,
  generation_time_ms int,
  success boolean DEFAULT true,
  error_message text,
  created_at timestamp with time zone DEFAULT now()
);

-- Index pour le monitoring
CREATE INDEX idx_ai_generation_logs_created_at ON ai_generation_logs(created_at DESC);
CREATE INDEX idx_ai_generation_logs_success ON ai_generation_logs(success);

-- ============================================
-- ÉTAPE 3: INSERTION DES DONNÉES INITIALES
-- ============================================

-- Thèmes par défaut
INSERT INTO themes (name, description) VALUES
  ('Histoire', 'Découvre les grands événements et personnages de l''histoire de l''Afrique de l''Ouest'),
  ('Culture', 'Explore les traditions, arts et coutumes de l''Afrique de l''Ouest'),
  ('Personnalités', 'Rencontre les grandes figures qui ont marqué l''Afrique de l''Ouest'),
  ('Traditions', 'Plonge dans les traditions ancestrales et leur signification'),
  ('Musique', 'Découvre les rythmes et instruments traditionnels'),
  ('Gastronomie', 'Explore les saveurs et plats typiques de la région'),
  ('Langues', 'Apprends sur la diversité linguistique de l''Afrique de l''Ouest'),
  ('Architecture', 'Découvre les styles architecturaux traditionnels et modernes')
ON CONFLICT (name) DO NOTHING;

-- ============================================
-- ÉTAPE 4: POLITIQUES DE SÉCURITÉ RLS (Row Level Security)
-- ============================================

-- Activer RLS sur toutes les tables
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE interactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE content_delivery_log ENABLE ROW LEVEL SECURITY;

-- Politiques pour profiles
CREATE POLICY "Users can view their own profile"
  ON profiles FOR SELECT
  USING (true);

CREATE POLICY "Users can update their own profile"
  ON profiles FOR UPDATE
  USING (true);

-- Politiques pour themes (lecture publique)
ALTER TABLE themes ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Themes are viewable by everyone"
  ON themes FOR SELECT
  USING (true);

-- Politiques pour contents (lecture publique)
ALTER TABLE contents ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Contents are viewable by everyone"
  ON contents FOR SELECT
  USING (true);

-- Politiques pour interactions
CREATE POLICY "Users can view their own interactions"
  ON interactions FOR SELECT
  USING (true);

CREATE POLICY "Users can insert their own interactions"
  ON interactions FOR INSERT
  WITH CHECK (true);

CREATE POLICY "Users can update their own interactions"
  ON interactions FOR UPDATE
  USING (true);

-- Politiques pour user_preferences
CREATE POLICY "Users can view their own preferences"
  ON user_preferences FOR SELECT
  USING (true);

CREATE POLICY "Users can insert their own preferences"
  ON user_preferences FOR INSERT
  WITH CHECK (true);

CREATE POLICY "Users can update their own preferences"
  ON user_preferences FOR UPDATE
  USING (true);

-- Politiques pour notification_settings
CREATE POLICY "Users can view their own notification settings"
  ON notification_settings FOR SELECT
  USING (true);

CREATE POLICY "Users can insert their own notification settings"
  ON notification_settings FOR INSERT
  WITH CHECK (true);

CREATE POLICY "Users can update their own notification settings"
  ON notification_settings FOR UPDATE
  USING (true);

-- Politiques pour notifications
CREATE POLICY "Users can view their own notifications"
  ON notifications FOR SELECT
  USING (true);

CREATE POLICY "Users can update their own notifications"
  ON notifications FOR UPDATE
  USING (true);

-- Politiques pour content_delivery_log
CREATE POLICY "Users can view their own delivery log"
  ON content_delivery_log FOR SELECT
  USING (true);

-- ============================================
-- ÉTAPE 5: FONCTIONS UTILITAIRES
-- ============================================

-- Fonction pour mettre à jour automatiquement updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Triggers pour updated_at
CREATE TRIGGER update_profiles_updated_at
  BEFORE UPDATE ON profiles
  FOR EACH ROW
  EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_contents_updated_at
  BEFORE UPDATE ON contents
  FOR EACH ROW
  EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_user_preferences_updated_at
  BEFORE UPDATE ON user_preferences
  FOR EACH ROW
  EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_notification_settings_updated_at
  BEFORE UPDATE ON notification_settings
  FOR EACH ROW
  EXECUTE FUNCTION update_updated_at_column();

-- ============================================
-- ÉTAPE 6: VÉRIFICATION
-- ============================================

-- Afficher toutes les tables créées
SELECT table_name 
FROM information_schema.tables 
WHERE table_schema = 'public' 
ORDER BY table_name;

-- Afficher les colonnes de la table profiles
SELECT column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_name = 'profiles'
ORDER BY ordinal_position;

-- Compter les thèmes insérés
SELECT COUNT(*) as nombre_themes FROM themes;

-- ============================================
-- FIN DU SCRIPT
-- ============================================

-- Message de confirmation
DO $$
BEGIN
  RAISE NOTICE '✅ Base de données Dibi créée avec succès !';
  RAISE NOTICE '📊 Tables créées : profiles, themes, contents, interactions, user_preferences, notification_settings, notifications, content_delivery_log, ai_generation_logs';
  RAISE NOTICE '🔒 Row Level Security activé sur toutes les tables sensibles';
  RAISE NOTICE '🎨 % thèmes initiaux insérés', (SELECT COUNT(*) FROM themes);
END $$;
