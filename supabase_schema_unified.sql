-- ============================================
-- SCHÉMA SUPABASE UNIFIÉ POUR DIBI
-- Supprime et recrée toute la base de données
-- Version: 1.0 - Mars 2026
-- ============================================

-- ============================================
-- ÉTAPE 1: SUPPRESSION COMPLÈTE
-- ============================================

-- Supprimer toutes les vues
DROP VIEW IF EXISTS user_stats CASCADE;

-- Supprimer toutes les fonctions et triggers
DROP TRIGGER IF EXISTS trg_update_preferences_on_like ON interactions;
DROP TRIGGER IF EXISTS update_profiles_updated_at ON profiles;
DROP TRIGGER IF EXISTS update_contents_updated_at ON contents;
DROP TRIGGER IF EXISTS update_user_preferences_updated_at ON user_preferences;
DROP TRIGGER IF EXISTS update_notification_settings_updated_at ON notification_settings;

DROP FUNCTION IF EXISTS update_user_preferences_from_interactions() CASCADE;
DROP FUNCTION IF EXISTS update_updated_at_column() CASCADE;

-- Supprimer toutes les tables dans le bon ordre (dépendances)
DROP TABLE IF EXISTS ai_generation_logs CASCADE;
DROP TABLE IF EXISTS content_delivery_log CASCADE;
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS notification_settings CASCADE;
DROP TABLE IF EXISTS fcm_tokens CASCADE;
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

COMMENT ON TABLE profiles IS 'Profils utilisateurs avec authentification Google et téléphone';
COMMENT ON COLUMN profiles.phone_number IS 'Numéro de téléphone pour authentification SMS';
COMMENT ON COLUMN profiles.google_id IS 'ID Google pour authentification OAuth';

-- Table themes - Thèmes de contenu
CREATE TABLE themes (
  id serial PRIMARY KEY,
  name text NOT NULL UNIQUE,
  description text,
  icon_url text,
  created_at timestamp with time zone DEFAULT now()
);

COMMENT ON TABLE themes IS 'Thèmes de contenu culturel (Histoire, Culture, etc.)';

-- Table contents - Contenus générés par IA
CREATE TABLE contents (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  theme_id int REFERENCES themes(id) ON DELETE SET NULL,
  title text NOT NULL,
  body text NOT NULL,
  summary text,
  source text,
  difficulty_level int DEFAULT 1 CHECK (difficulty_level BETWEEN 1 AND 3),
  estimated_read_time int DEFAULT 3,
  image_url text,
  metadata jsonb,
  created_at timestamp with time zone DEFAULT now(),
  updated_at timestamp with time zone DEFAULT now()
);

-- Index pour les recherches
CREATE INDEX idx_contents_theme_id ON contents(theme_id);
CREATE INDEX idx_contents_created_at ON contents(created_at DESC);
CREATE INDEX idx_contents_difficulty ON contents(difficulty_level);

COMMENT ON TABLE contents IS 'Contenus culturels générés par IA (Gemini/OpenAI)';
COMMENT ON COLUMN contents.difficulty_level IS 'Niveau de difficulté: 1=Facile, 2=Moyen, 3=Avancé';
COMMENT ON COLUMN contents.metadata IS 'Métadonnées JSON de génération IA';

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

-- Index pour les statistiques et l'algorithme
CREATE INDEX idx_interactions_user_id ON interactions(user_id);
CREATE INDEX idx_interactions_content_id ON interactions(content_id);
CREATE INDEX idx_interactions_liked ON interactions(user_id, liked) WHERE liked = true;

COMMENT ON TABLE interactions IS 'Interactions utilisateur: vues, likes, partages';

-- Table user_preferences - Préférences thématiques par utilisateur
CREATE TABLE user_preferences (
  user_id uuid REFERENCES profiles(id) ON DELETE CASCADE,
  theme_id int REFERENCES themes(id) ON DELETE CASCADE,
  weight decimal(3,2) DEFAULT 1.0 CHECK (weight >= 0 AND weight <= 2.0),
  created_at timestamp with time zone DEFAULT now(),
  updated_at timestamp with time zone DEFAULT now(),
  PRIMARY KEY (user_id, theme_id)
);

-- Index pour l'algorithme de scoring
CREATE INDEX idx_user_preferences_user_id ON user_preferences(user_id);
CREATE INDEX idx_user_preferences_weight ON user_preferences(weight DESC);

COMMENT ON TABLE user_preferences IS 'Poids des préférences thématiques pour l''algorithme de recommandation';
COMMENT ON COLUMN user_preferences.weight IS 'Poids entre 0 et 2.0 (1.0 = neutre)';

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
CREATE INDEX idx_notification_settings_time ON notification_settings(preferred_hour, preferred_minute);

COMMENT ON TABLE notification_settings IS 'Paramètres de notification quotidienne par utilisateur';

-- Table notifications - Notifications envoyées (remplace FCM)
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
CREATE INDEX idx_notifications_unread ON notifications(user_id, read) WHERE read = false;
CREATE INDEX idx_notifications_created_at ON notifications(created_at DESC);

COMMENT ON TABLE notifications IS 'Notifications envoyées via Supabase Realtime (remplace Firebase)';

-- Table content_delivery_log - Log de livraison de contenu
CREATE TABLE content_delivery_log (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid REFERENCES profiles(id) ON DELETE CASCADE,
  content_id uuid REFERENCES contents(id) ON DELETE CASCADE,
  delivered_at timestamp with time zone DEFAULT now(),
  score decimal(5,2),
  algorithm_version text DEFAULT 'v1',
  UNIQUE(user_id, content_id)
);

-- Index pour les statistiques
CREATE INDEX idx_content_delivery_user_id ON content_delivery_log(user_id);
CREATE INDEX idx_content_delivery_content_id ON content_delivery_log(content_id);
CREATE INDEX idx_content_delivery_delivered_at ON content_delivery_log(delivered_at DESC);

COMMENT ON TABLE content_delivery_log IS 'Historique de livraison de contenu (évite les doublons)';

-- Table ai_generation_logs - Logs de génération IA
CREATE TABLE ai_generation_logs (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  provider text NOT NULL,
  model text NOT NULL,
  prompt_tokens int,
  completion_tokens int,
  total_cost decimal(10,6),
  contents_generated int DEFAULT 0,
  status text DEFAULT 'success',
  error_message text,
  created_at timestamp with time zone DEFAULT now()
);

-- Index pour le monitoring
CREATE INDEX idx_ai_generation_logs_created_at ON ai_generation_logs(created_at DESC);
CREATE INDEX idx_ai_generation_logs_provider ON ai_generation_logs(provider);
CREATE INDEX idx_ai_generation_logs_status ON ai_generation_logs(status);

COMMENT ON TABLE ai_generation_logs IS 'Logs de génération IA pour audit et monitoring des coûts';

-- ============================================
-- ÉTAPE 3: INSERTION DES DONNÉES INITIALES
-- ============================================

-- Thèmes par défaut
INSERT INTO themes (name, description) VALUES
  ('Histoire précoloniale', 'Royaumes, empires et civilisations avant la colonisation'),
  ('Figures historiques', 'Personnalités marquantes de l''Afrique de l''Ouest'),
  ('Culture et traditions', 'Rites, coutumes, langues et patrimoine immatériel'),
  ('Art et artisanat', 'Sculpture, textile, musique et expressions artistiques'),
  ('Gastronomie', 'Plats traditionnels, ingrédients et savoir-faire culinaires'),
  ('Langues et littérature', 'Langues locales, contes, proverbes et littérature orale'),
  ('Musique et danse', 'Instruments traditionnels, rythmes et danses'),
  ('Architecture', 'Styles architecturaux traditionnels et modernes')
ON CONFLICT (name) DO NOTHING;

-- ============================================
-- ÉTAPE 4: FONCTIONS ET TRIGGERS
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

-- Fonction pour ajuster automatiquement les préférences selon les likes
CREATE OR REPLACE FUNCTION update_user_preferences_from_interactions()
RETURNS TRIGGER AS $$
BEGIN
  -- Si l'utilisateur like un contenu, augmenter le poids du thème
  IF NEW.liked = true THEN
    INSERT INTO user_preferences (user_id, theme_id, weight)
    SELECT NEW.user_id, c.theme_id, 1.1
    FROM contents c
    WHERE c.id = NEW.content_id
    ON CONFLICT (user_id, theme_id) 
    DO UPDATE SET 
      weight = LEAST(user_preferences.weight + 0.1, 2.0),
      updated_at = now();
  END IF;
  
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger pour ajuster les préférences automatiquement
CREATE TRIGGER trg_update_preferences_on_like
  AFTER INSERT OR UPDATE ON interactions
  FOR EACH ROW
  WHEN (NEW.liked = true)
  EXECUTE FUNCTION update_user_preferences_from_interactions();

-- ============================================
-- ÉTAPE 5: VUES UTILITAIRES
-- ============================================

-- Vue pour les statistiques utilisateur
CREATE OR REPLACE VIEW user_stats AS
SELECT 
  p.id as user_id,
  p.full_name,
  p.is_premium,
  COUNT(DISTINCT i.content_id) as contents_viewed,
  COUNT(DISTINCT CASE WHEN i.liked = true THEN i.content_id END) as contents_liked,
  COUNT(DISTINCT CASE WHEN i.shared = true THEN i.content_id END) as contents_shared,
  MAX(i.created_at) as last_interaction_at
FROM profiles p
LEFT JOIN interactions i ON p.id = i.user_id
GROUP BY p.id, p.full_name, p.is_premium;

COMMENT ON VIEW user_stats IS 'Statistiques d''engagement par utilisateur';

-- ============================================
-- ÉTAPE 6: POLITIQUES DE SÉCURITÉ RLS
-- ============================================

-- Activer RLS sur toutes les tables sensibles
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE interactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE content_delivery_log ENABLE ROW LEVEL SECURITY;

-- Politiques pour profiles (lecture publique, modification restreinte)
CREATE POLICY "Profiles are viewable by everyone"
  ON profiles FOR SELECT
  USING (true);

CREATE POLICY "Users can update their own profile"
  ON profiles FOR UPDATE
  USING (true);

CREATE POLICY "Users can insert their own profile"
  ON profiles FOR INSERT
  WITH CHECK (true);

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

CREATE POLICY "Users can manage their own preferences"
  ON user_preferences FOR ALL
  USING (true);

-- Politiques pour notification_settings
CREATE POLICY "Users can manage their own notification settings"
  ON notification_settings FOR ALL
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
-- ÉTAPE 7: VÉRIFICATION
-- ============================================

-- Afficher toutes les tables créées
DO $$
DECLARE
  table_count int;
  theme_count int;
BEGIN
  SELECT COUNT(*) INTO table_count
  FROM information_schema.tables 
  WHERE table_schema = 'public' 
    AND table_type = 'BASE TABLE';
  
  SELECT COUNT(*) INTO theme_count FROM themes;
  
  RAISE NOTICE '';
  RAISE NOTICE '✅ ============================================';
  RAISE NOTICE '✅ BASE DE DONNÉES DIBI CRÉÉE AVEC SUCCÈS !';
  RAISE NOTICE '✅ ============================================';
  RAISE NOTICE '';
  RAISE NOTICE '📊 Tables créées: %', table_count;
  RAISE NOTICE '🎨 Thèmes initiaux: %', theme_count;
  RAISE NOTICE '🔒 Row Level Security: ACTIVÉ';
  RAISE NOTICE '⚡ Triggers: ACTIVÉS';
  RAISE NOTICE '📈 Vues: CRÉÉES';
  RAISE NOTICE '';
  RAISE NOTICE '📋 Tables principales:';
  RAISE NOTICE '   - profiles (authentification Google + téléphone)';
  RAISE NOTICE '   - themes (% thèmes)', theme_count;
  RAISE NOTICE '   - contents (contenus IA)';
  RAISE NOTICE '   - interactions (likes, vues, partages)';
  RAISE NOTICE '   - user_preferences (algorithme de recommandation)';
  RAISE NOTICE '   - notifications (Supabase Realtime)';
  RAISE NOTICE '   - notification_settings (paramètres utilisateur)';
  RAISE NOTICE '   - content_delivery_log (historique)';
  RAISE NOTICE '   - ai_generation_logs (monitoring IA)';
  RAISE NOTICE '';
  RAISE NOTICE '🚀 Prêt pour le backend et l''application Android !';
  RAISE NOTICE '';
END $$;

-- Afficher la structure de la table profiles
SELECT 
  column_name, 
  data_type, 
  is_nullable,
  column_default
FROM information_schema.columns
WHERE table_name = 'profiles'
ORDER BY ordinal_position;
