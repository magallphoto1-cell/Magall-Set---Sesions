package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Generates a complete, standalone, responsive editorial HTML5 web catalog
 * matching the chosen presentation style and light/dark mode so clients can view
 * and filter the photo session in any browser without installing the Android app.
 */
object WebCatalogExporter {

    fun buildHtml(
        context: Context,
        session: PhotoSession,
        photos: List<SessionPhoto>,
        studioName: String,
        style: PresentationStyle,
        isDark: Boolean,
    ): String {
        val coverSrc = resolveExportSrc(context, session.coverImageUrl)
        val safeTitle = escapeHtml(session.title)
        val safeClient = escapeHtml(session.clientName)
        val safeStudio = escapeHtml(studioName.ifBlank { "MagallSet" })
        val safeDate = escapeHtml(session.sessionDate)
        val safeDesc = escapeHtml(session.description ?: "")
        val safeExternalUrl = session.externalCatalogUrl
            ?.trim()
            ?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
        val driveLinkHtml = if (safeExternalUrl != null) {
            val label = if (safeExternalUrl.contains("drive.google.com", ignoreCase = true)) {
                "Ver carpeta en Google Drive"
            } else {
                "Ver galería en línea"
            }
            """<a class="drive-link" href="${escapeHtml(safeExternalUrl)}" target="_blank" rel="noopener noreferrer">$label</a>"""
        } else ""

        val sets = buildList {
            add("Todas")
            addAll(photos.map { it.setName }.distinct())
            add("Favoritas")
        }

        val lightPalette = paletteFor(style, dark = false)
        val darkPalette = paletteFor(style, dark = true)
        val initialPalette = if (isDark) darkPalette else lightPalette
        val altPalette = if (isDark) lightPalette else darkPalette

        val tabsHtml = sets.joinToString("\n") { set ->
            val active = if (set == "Todas") "active" else ""
            val label = if (set == "Favoritas") "Favoritas (<span id=\"fav-count\">${photos.count { it.clientFavorite }}</span>)" else escapeHtml(set)
            """<button class="tab $active" data-filter="${escapeHtml(set)}">$label</button>"""
        }

        val resolvedRawSources = photos.map { resolveExportSrc(context, it.imageUrl) }

        val cardsHtml = photos.mapIndexed { index, photo ->
            val src = escapeHtml(resolvedRawSources[index])
            val favClass = if (photo.clientFavorite) "is-fav" else ""
            val frameTag = if (style == PresentationStyle.CINEMATOGRAFICO) "FRAME ${"%02d".format(index + 1)} · " else ""
            val hudTag = if (style == PresentationStyle.FUTURISTA) """<span class="hud">IMG_${"%02d".format(index + 1)}</span>""" else ""
            val captionBlock = if (style == PresentationStyle.GALERIA || style == PresentationStyle.EDITORIAL || style == PresentationStyle.CINEMATOGRAFICO) {
                """<div class="plaque"><span>$frameTag${escapeHtml(photo.title)}</span><small>${escapeHtml(photo.cameraMeta ?: photo.setName)}</small></div>"""
            } else ""
            """
            <article class="card $favClass" data-index="$index" data-set="${escapeHtml(photo.setName)}" data-fav="${photo.clientFavorite}" onclick="openLightbox($index)">
              <div class="img-wrap">
                <img src="$src" alt="${escapeHtml(photo.title)}" loading="lazy" />
                $hudTag
                <button class="fav-dot" aria-label="Favorita" onclick="toggleFav(event, this)">${if (photo.clientFavorite) "&#9829;" else "&#9825;"}</button>
              </div>
              $captionBlock
            </article>
            """.trimIndent()
        }.joinToString("\n")

        val photosJs = photos.mapIndexed { index, photo ->
            """{src:${jsString(resolvedRawSources[index])},title:${jsString(photo.title)},meta:${jsString(photo.cameraMeta ?: photo.setName)}}"""
        }.joinToString(",")

        val titleFont = if (style == PresentationStyle.FUTURISTA) "'Space Grotesk','Segoe UI',sans-serif" else "'Georgia','Playfair Display',serif"
        val letterboxCss = if (style == PresentationStyle.CINEMATOGRAFICO) "border-top:8px solid #000;border-bottom:8px solid #000;" else ""
        val logoSvg = """<svg width="24" height="24" viewBox="0 0 108 108" fill="currentColor" aria-hidden="true"><rect x="44" y="52" width="4" height="34"/><rect x="52" y="37" width="4" height="34"/><rect x="60" y="22" width="4" height="40"/><rect x="44" y="52" width="20" height="4"/></svg>"""
        val initialModeLabel = if (isDark) "Claro" else "Oscuro"
        val altModeLabel = if (isDark) "Oscuro" else "Claro"

        return """<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width,initial-scale=1.0" />
<title>$safeTitle — $safeStudio</title>
<style>
  :root {
    --bg:${initialPalette.bg}; --surface:${initialPalette.surface}; --fg:${initialPalette.fg};
    --muted:${initialPalette.muted}; --accent:${initialPalette.accent}; --line:${initialPalette.line};
    --radius:${initialPalette.radius}; --gap:${initialPalette.gap}; --mat:${initialPalette.mat};
  }
  body.alt-mode {
    --bg:${altPalette.bg}; --surface:${altPalette.surface}; --fg:${altPalette.fg};
    --muted:${altPalette.muted}; --accent:${altPalette.accent}; --line:${altPalette.line};
  }
  *{box-sizing:border-box;margin:0;padding:0}
  body{background:var(--bg);color:var(--fg);font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;transition:background .25s,color .25s}
  .hero{position:relative;height:88vh;min-height:480px;display:flex;align-items:center;justify-content:center;text-align:center;overflow:hidden;background:#0e0e11}
  .hero img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;filter:brightness(.72)}
  .hero-shade{position:absolute;inset:0;background:linear-gradient(to bottom,rgba(0,0,0,.22),rgba(0,0,0,.58))}
  .hero-content{position:relative;z-index:2;color:#fff;padding:24px;max-width:720px}
  .hero-kicker{font-size:11px;letter-spacing:3px;text-transform:uppercase;opacity:.88;margin-bottom:14px}
  .hero h1{font-family:$titleFont;font-size:clamp(32px,6vw,58px);letter-spacing:5px;text-transform:uppercase;font-weight:400;margin-bottom:12px}
  .hero-date{font-size:12px;letter-spacing:2.5px;text-transform:uppercase;opacity:.86;margin-bottom:28px}
  .hero-btn{background:transparent;color:#fff;border:1px solid rgba(255,255,255,.85);padding:13px 32px;font-size:11px;letter-spacing:2.5px;text-transform:uppercase;cursor:pointer;border-radius:var(--radius)}
  .hero-btn:hover{background:#fff;color:#111}
  .hero-studio{position:absolute;bottom:24px;left:0;right:0;display:flex;align-items:center;justify-content:center;gap:8px;color:rgba(255,255,255,.85);font-size:11px;letter-spacing:3px;text-transform:uppercase;z-index:2}
  .toolbar{position:sticky;top:0;z-index:20;background:var(--bg);border-bottom:1px solid var(--line);padding:14px 20px;display:flex;align-items:center;justify-content:space-between;gap:12px}
  .toolbar-left{display:flex;align-items:center;gap:10px}
  .toolbar-title{font-family:$titleFont;font-size:15px;letter-spacing:2px;text-transform:uppercase}
  .toolbar-sub{font-size:10px;color:var(--muted);letter-spacing:2px;text-transform:uppercase;margin-top:2px}
  .tabs{display:flex;gap:22px;padding:16px 20px 0;overflow-x:auto;border-bottom:1px solid var(--line)}
  .tab{background:none;border:none;color:var(--muted);padding:10px 2px 14px;font-size:11px;letter-spacing:2px;text-transform:uppercase;cursor:pointer;border-bottom:2px solid transparent;white-space:nowrap}
  .tab.active{color:var(--fg);border-bottom-color:var(--accent)}
  .desc{padding:18px 20px 4px;color:var(--muted);font-size:13px;max-width:680px;line-height:1.6}
  .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:var(--gap);padding:20px}
  .empty-filter{grid-column:1/-1;text-align:center;color:var(--muted);padding:48px 16px;font-size:13px}
  .card{background:var(--surface);padding:var(--mat);border-radius:var(--radius);overflow:hidden;cursor:pointer;border:${if (style == PresentationStyle.FUTURISTA) "1px solid var(--line)" else "none"};$letterboxCss}
  .img-wrap{position:relative;overflow:hidden;border-radius:var(--radius)}
  .card img{width:100%;aspect-ratio:${if (style == PresentationStyle.CINEMATOGRAFICO) "16/9" else "4/3"};object-fit:cover;display:block;transition:transform .35s ease}
  .card:hover img{transform:scale(1.03)}
  .hud{position:absolute;bottom:8px;left:8px;background:rgba(0,0,0,.58);color:#38BDF8;border:1px solid rgba(56,189,248,.5);border-radius:6px;padding:2px 6px;font-size:10px;letter-spacing:1.2px;font-family:monospace}
  .fav-dot{position:absolute;top:10px;right:10px;width:40px;height:40px;border-radius:50%;border:none;background:rgba(0,0,0,.45);color:#fff;font-size:17px;cursor:pointer;backdrop-filter:blur(6px)}
  .card.is-fav .fav-dot{color:#f472b6}
  .plaque{padding:12px 4px 2px;display:flex;justify-content:space-between;align-items:baseline;gap:8px;font-size:11px;letter-spacing:1.2px;text-transform:uppercase}
  .plaque small{color:var(--muted);font-size:10px;text-transform:none;letter-spacing:.4px}
  .lightbox{display:none;position:fixed;inset:0;z-index:50;background:rgba(0,0,0,.96);color:#fff;flex-direction:column;justify-content:space-between;padding:20px;touch-action:pan-y}
  .lightbox.open{display:flex}
  .lb-top{display:flex;justify-content:space-between;align-items:center;font-size:12px;letter-spacing:2px;gap:8px}
  .lb-btn{background:none;border:1px solid rgba(255,255,255,.35);color:#fff;padding:10px 14px;cursor:pointer;font-size:12px;min-width:44px;min-height:44px}
  .lb-img{max-width:100%;max-height:72vh;object-fit:contain;margin:auto;user-select:none}
  .lb-meta{text-align:center;font-size:12px;letter-spacing:1px;opacity:.82}
  .theme-toggle{padding:10px 14px;border:1px solid var(--line);border-radius:var(--radius);font-size:10px;letter-spacing:1.8px;text-transform:uppercase;background:none;color:var(--fg);cursor:pointer;min-height:44px}
  footer{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:14px;padding:42px 20px;color:var(--muted);font-size:11px;letter-spacing:2px;text-transform:uppercase;border-top:1px solid var(--line);margin-top:24px}
  .footer-brand{display:flex;align-items:center;gap:8px}
  .drive-link{display:inline-block;padding:10px 22px;border:1px solid var(--accent);border-radius:var(--radius);color:var(--fg);text-decoration:none;font-size:10px;letter-spacing:2px;text-transform:uppercase}
  .legal-link{background:none;border:none;color:var(--muted);font-size:10px;letter-spacing:1.6px;text-transform:uppercase;text-decoration:underline;cursor:pointer;min-height:44px;padding:8px 12px}
  .legal-modal{display:none;position:fixed;inset:0;z-index:60;background:rgba(0,0,0,.72);align-items:center;justify-content:center;padding:20px}
  .legal-modal.open{display:flex}
  .legal-box{background:var(--surface);color:var(--fg);border:1px solid var(--line);border-radius:var(--radius);max-width:560px;width:100%;max-height:82vh;overflow-y:auto;padding:24px;text-align:left;line-height:1.55;font-size:13px}
  .legal-box h2{font-family:$titleFont;font-size:17px;letter-spacing:1.6px;text-transform:uppercase;margin-bottom:12px}
  .legal-box h3{font-size:11px;letter-spacing:1.8px;text-transform:uppercase;color:var(--accent);margin:14px 0 4px}
  .legal-box p{color:var(--muted);font-size:12.5px}
  .legal-close{margin-top:18px;width:100%;min-height:44px;background:none;border:1px solid var(--line);color:var(--fg);text-transform:uppercase;letter-spacing:2px;font-size:11px;cursor:pointer;border-radius:var(--radius)}
  .hidden{display:none!important}
</style>
</head>
<body>
<section class="hero">
  <img src="${escapeHtml(coverSrc)}" alt="$safeTitle" />
  <div class="hero-shade"></div>
  <div class="hero-content">
    <div class="hero-kicker">$safeClient · ${style.displayName}</div>
    <h1>$safeTitle</h1>
    <div class="hero-date">$safeDate</div>
    <button class="hero-btn" onclick="document.getElementById('gallery').scrollIntoView({behavior:'smooth'})">Ver Galería</button>
  </div>
  <div class="hero-studio">$logoSvg<span>$safeStudio</span></div>
</section>

<header class="toolbar" id="gallery">
  <div class="toolbar-left">
    $logoSvg
    <div>
      <div class="toolbar-title">$safeTitle</div>
      <div class="toolbar-sub">$safeStudio · ${photos.size} fotografías</div>
    </div>
  </div>
  <button class="theme-toggle" id="themeBtn" onclick="toggleMode()">$initialModeLabel</button>
</header>

<nav class="tabs" id="tabs">$tabsHtml</nav>
${if (safeDesc.isNotBlank()) """<p class="desc">$safeDesc</p>""" else ""}
<main class="grid" id="grid">
  $cardsHtml
  <div class="empty-filter hidden" id="empty-filter">No hay fotografías en este set todavía.</div>
</main>

<div class="lightbox" id="lightbox" role="dialog" aria-modal="true">
  <div class="lb-top">
    <span id="lb-count">1 / ${photos.size}</span>
    <div>
      <button class="lb-btn" aria-label="Anterior" onclick="stepLb(-1)">&#8592;</button>
      <button class="lb-btn" aria-label="Siguiente" onclick="stepLb(1)">&#8594;</button>
      <button class="lb-btn" onclick="closeLb()">Cerrar</button>
    </div>
  </div>
  <img id="lb-img" class="lb-img" src="" alt="" />
  <div class="lb-meta" id="lb-meta"></div>
</div>

<footer>$driveLinkHtml<div class="footer-brand">$logoSvg<span>$safeStudio · MagallSet</span></div><button class="legal-link" type="button" onclick="openLegal()">Seguridad, cookies y términos</button></footer>

<div class="legal-modal" id="legalModal" role="dialog" aria-modal="true" aria-labelledby="legalTitle" onclick="if(event.target===this)closeLegal()">
  <div class="legal-box">
    <h2 id="legalTitle">Aviso legal y privacidad</h2>
    <h3>Política de cookies</h3>
    <p>Este catálogo web HTML5 no utiliza cookies, analítica, publicidad ni almacenamiento local (localStorage/sessionStorage). Las favoritas marcadas permanecen únicamente en la memoria de esta pestaña mientras está abierta. No se requiere banner de consentimiento para este archivo.</p>
    <h3>Seguridad y servicios externos</h3>
    <p>Si el catálogo carga imágenes o enlaces desde Google Drive u otro dominio HTTPS, esos servicios externos pueden aplicar sus propias cookies técnicas o políticas de privacidad.</p>
    <h3>Términos y propiedad intelectual</h3>
    <p>Todas las fotografías pertenecen a $safeStudio. Su acceso se concede únicamente para visualización personal conforme al acuerdo con el estudio; queda prohibida su reproducción o uso comercial sin autorización.</p>
    <button class="legal-close" type="button" onclick="closeLegal()">Cerrar</button>
  </div>
</div>

<script>
const PHOTOS = [$photosJs];
let visibleIndices = PHOTOS.map((_, i) => i);
let curPos = 0;
let activeFilter = 'Todas';
let touchStartX = null;

function toggleMode() {
  const alt = document.body.classList.toggle('alt-mode');
  document.getElementById('themeBtn').textContent = alt ? '$altModeLabel' : '$initialModeLabel';
}

function applyFilter() {
  visibleIndices = [];
  let favCount = 0;
  document.querySelectorAll('.card').forEach(c => {
    const isFav = c.classList.contains('is-fav');
    if (isFav) favCount++;
    const show = activeFilter === 'Todas' || (activeFilter === 'Favoritas' ? isFav : c.dataset.set === activeFilter);
    c.classList.toggle('hidden', !show);
    if (show) visibleIndices.push(Number(c.dataset.index));
  });
  const countEl = document.getElementById('fav-count');
  if (countEl) countEl.textContent = favCount;
  document.getElementById('empty-filter').classList.toggle('hidden', visibleIndices.length > 0);
}

document.querySelectorAll('.tab[data-filter]').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab[data-filter]').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    activeFilter = btn.dataset.filter;
    applyFilter();
  });
});

function toggleFav(e, btn) {
  e.stopPropagation();
  const card = btn.closest('.card');
  const nowFav = card.classList.toggle('is-fav');
  card.dataset.fav = nowFav ? 'true' : 'false';
  btn.innerHTML = nowFav ? '&#9829;' : '&#9825;';
  applyFilter();
}

function openLightbox(photoIndex) {
  if (!PHOTOS.length) return;
  const foundPos = visibleIndices.indexOf(photoIndex);
  curPos = foundPos >= 0 ? foundPos : 0;
  if (!visibleIndices.length) return;
  renderLb();
  document.getElementById('lightbox').classList.add('open');
}

function stepLb(d) {
  if (!visibleIndices.length) return;
  curPos = (curPos + d + visibleIndices.length) % visibleIndices.length;
  renderLb();
}

function closeLb() {
  document.getElementById('lightbox').classList.remove('open');
}

function renderLb() {
  const p = PHOTOS[visibleIndices[curPos]];
  document.getElementById('lb-img').src = p.src;
  document.getElementById('lb-img').alt = p.title;
  document.getElementById('lb-count').textContent = (curPos + 1) + ' / ' + visibleIndices.length;
  document.getElementById('lb-meta').textContent = p.title + ' — ' + p.meta;
}

const lb = document.getElementById('lightbox');
lb.addEventListener('touchstart', e => { touchStartX = e.changedTouches[0].clientX; }, {passive: true});
lb.addEventListener('touchend', e => {
  if (touchStartX === null) return;
  const dx = e.changedTouches[0].clientX - touchStartX;
  touchStartX = null;
  if (Math.abs(dx) > 48) stepLb(dx < 0 ? 1 : -1);
}, {passive: true});

function openLegal() {
  document.getElementById('legalModal').classList.add('open');
}

function closeLegal() {
  document.getElementById('legalModal').classList.remove('open');
}

document.addEventListener('keydown', e => {
  if (e.key === 'Escape') { closeLegal(); closeLb(); return; }
  if (!lb.classList.contains('open')) return;
  if (e.key === 'ArrowRight') stepLb(1);
  if (e.key === 'ArrowLeft') stepLb(-1);
});
</script>
</body>
</html>"""
    }

    private fun paletteFor(style: PresentationStyle, dark: Boolean): CatalogPalette = when (style) {
        PresentationStyle.MINIMALISTA -> if (dark)
            CatalogPalette("#0E0E11", "#17171B", "#F5F3EE", "#A8A59E", "#D8B477", "#2D2D36", "0px", "6px", "0px")
        else
            CatalogPalette("#FAF9F6", "#FFFFFF", "#121214", "#6B6A66", "#121214", "#E2DDD3", "0px", "6px", "0px")
        PresentationStyle.FUTURISTA -> if (dark)
            CatalogPalette("#070A12", "#0E1422", "#F1F5F9", "#94A3B8", "#38BDF8", "#25344F", "14px", "12px", "0px")
        else
            CatalogPalette("#F3F7FD", "#FFFFFF", "#0B1220", "#475569", "#0284C7", "#CBD5E1", "14px", "12px", "0px")
        PresentationStyle.EDITORIAL -> if (dark)
            CatalogPalette("#1A1412", "#241C18", "#F5EDE3", "#B5A59A", "#E4B98E", "#453730", "2px", "16px", "0px")
        else
            CatalogPalette("#FBF7F0", "#FFFFFF", "#1A1412", "#6B5D54", "#B56A45", "#DCD2C2", "2px", "16px", "0px")
        PresentationStyle.GALERIA -> if (dark)
            CatalogPalette("#141416", "#1E1E22", "#F2F2EE", "#9F9FA6", "#EAEAE6", "#35353C", "0px", "20px", "14px")
        else
            CatalogPalette("#F7F7F5", "#FFFFFF", "#121214", "#63635E", "#2B2B2E", "#D9D9D3", "0px", "20px", "14px")
        PresentationStyle.CINEMATOGRAFICO -> if (dark)
            CatalogPalette("#09090B", "#131317", "#F4F1EC", "#9B9891", "#E8A84C", "#303039", "0px", "18px", "0px")
        else
            CatalogPalette("#F5F3EF", "#FBF9F5", "#121214", "#625D54", "#B8741E", "#D6D0C4", "0px", "18px", "0px")
    }

    fun exportAndShareHtml(
        context: Context,
        session: PhotoSession,
        photos: List<SessionPhoto>,
        studioName: String,
        style: PresentationStyle,
        isDark: Boolean,
    ): Result<Unit> {
        return try {
            val html = buildHtml(context, session, photos, studioName, style, isDark)
            val dir = File(context.cacheDir, "catalogs").apply { mkdirs() }
            val safeName = session.shareCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "catalogo" }
            val outFile = File(dir, "catalogo_${safeName}.html")
            outFile.writeText(html, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
            val directUrl = session.externalCatalogUrl
                ?.trim()
                ?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Catálogo fotográfico: ${session.title}")
                putExtra(
                    Intent.EXTRA_TEXT,
                    buildString {
                        append("Hola ${session.clientName}, aquí tienes la vista de cliente de tu sesión \"${session.title}\" (estilo ${style.displayName}). Ábrela directamente en tu navegador, no necesitas descargar ninguna app.")
                        if (directUrl != null) {
                            append("\n\nEnlace directo:\n$directUrl")
                        }
                    },
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Compartir catálogo web"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveExportSrc(context: Context, url: String): String {
        if (url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) {
            return url
        }
        if (url.startsWith("content://")) {
            return encodeContentUriAsDataUri(context, url) ?: encodeDrawableAsDataUri(context, R.drawable.img_hero_editorial)
        }
        val resId = when (url) {
            PresetMedia.HERO_EDITORIAL -> R.drawable.img_hero_editorial
            PresetMedia.SAMPLE_MINIMAL -> R.drawable.img_sample_minimal
            PresetMedia.SAMPLE_FUTURISTIC -> R.drawable.img_sample_futuristic
            PresetMedia.SAMPLE_CLASSIC -> R.drawable.img_sample_classic
            else -> R.drawable.img_hero_editorial
        }
        return encodeDrawableAsDataUri(context, resId)
    }

    private fun encodeContentUriAsDataUri(context: Context, uriString: String): String? {
        return try {
            val uri = uriString.toUri()
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sample = 1
            while (opts.outWidth / sample > 1200 || opts.outHeight / sample > 1200) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 76, baos)
            "data:image/jpeg;base64,${Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)}"
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeDrawableAsDataUri(context: Context, resId: Int): String {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return ""
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 76, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun jsString(text: String): String {
        val escaped = text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
            .replace("</", "<\\/")
        return "\"$escaped\""
    }

    private data class CatalogPalette(
        val bg: String,
        val surface: String,
        val fg: String,
        val muted: String,
        val accent: String,
        val line: String,
        val radius: String,
        val gap: String,
        val mat: String,
    )
}
