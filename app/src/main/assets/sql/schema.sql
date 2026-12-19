-- =====================================================================
-- پایگاه داده SQLite اپلیکیشن «استاد شهریار»
-- شامل جداول: اشعار (poems)، ابیات (beits)، دانلودها (downloads)
-- طراحی‌شده با قابلیت ذخیره تایم‌استمپ دقیق (میلی‌ثانیه) برای همگام‌سازی صوت و متن
-- =====================================================================

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS poems (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    title TEXT NOT NULL,
    full_text TEXT NOT NULL,
    language TEXT NOT NULL,              -- 'فارسی' یا 'ترکی آذری'
    category TEXT NOT NULL,              -- 'غزلیات'، 'قصاید'، 'مثنوی‌ها'، 'رباعیات'، 'منظومه حیدربابایه سلام' و ...
    secondary_tags TEXT NOT NULL DEFAULT '', -- برچسب‌های موضوعی جداشده با کاما (مانند: عاشقانه,عرفانی,اجتماعی)
    audio_path TEXT,                     -- مسیر محلی فایل صوتی واقعی در حافظه اختصاصی برنامه
    remote_audio_url TEXT,               -- نشانی اینترنتی مستقیم فایل صوتی دارای مجوز
    audio_attribution TEXT NOT NULL DEFAULT '', -- یادداشت منبع و وضعیت واقعی بودن صوت
    image_res_name TEXT NOT NULL DEFAULT 'img_poem_cover',
    is_favorite INTEGER NOT NULL DEFAULT 0,
    is_featured INTEGER NOT NULL DEFAULT 0,
    is_sample_timing INTEGER NOT NULL DEFAULT 0,
    last_read_at INTEGER NOT NULL DEFAULT 0,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS beits (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    poem_id INTEGER NOT NULL,
    couplet_number INTEGER NOT NULL,
    first_hemistich TEXT NOT NULL,       -- مصرع اول
    second_hemistich TEXT NOT NULL,      -- مصرع دوم
    start_time_ms INTEGER NOT NULL DEFAULT 0, -- زمان شروع خوانش بیت (میلی‌ثانیه)
    end_time_ms INTEGER NOT NULL DEFAULT 0,   -- زمان پایان خوانش بیت (میلی‌ثانیه)
    is_favorite INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (poem_id) REFERENCES poems(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS downloads (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    poem_id INTEGER NOT NULL UNIQUE,
    file_path TEXT NOT NULL DEFAULT '',
    source_url TEXT NOT NULL DEFAULT '',
    file_size_bytes INTEGER NOT NULL DEFAULT 0,
    duration_ms INTEGER NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'NOT_DOWNLOADED', -- NOT_DOWNLOADED | DOWNLOADING | DOWNLOADED | LOCAL_IMPORTED | FAILED
    progress_percent INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    updated_at INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (poem_id) REFERENCES poems(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_poems_category ON poems(category);
CREATE INDEX IF NOT EXISTS idx_poems_language ON poems(language);
CREATE INDEX IF NOT EXISTS idx_poems_favorite ON poems(is_favorite);
CREATE INDEX IF NOT EXISTS idx_beits_poem_id ON beits(poem_id);
CREATE INDEX IF NOT EXISTS idx_beits_timing ON beits(poem_id, start_time_ms, end_time_ms);
CREATE INDEX IF NOT EXISTS idx_downloads_status ON downloads(status);
