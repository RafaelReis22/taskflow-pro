-- Plano Gratuito exporta em JSON; Pro+ ganha PDF e CSV. O enum export_format
-- só tinha CSV/PDF — não havia como o plano Free exportar nada de verdade,
-- mesmo a página de preços anunciando "Exportação básica (JSON)".
ALTER TYPE export_format ADD VALUE IF NOT EXISTS 'JSON';
