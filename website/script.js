const SNIPPETS = {
  rail: `@Immutable
data class WatchActionUiState(
    val likeCount: Long,
    val dislikeCount: Long,
    val isLiked: Boolean,
    val isDisliked: Boolean,
    val isSaved: Boolean
)

@Composable
fun WatchActionRail(
    state: WatchActionUiState, // Never receives currentPositionMs
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onBookmarkMoment: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
)`,
  tokens: `fun Modifier.lumaGlass(
    shape: Shape,
    tokens: LumaColorTokens = LumaTokens.Amoled,
    highVisualEffects: Boolean = false
): Modifier {
    val borderBrush = Brush.verticalGradient(
        colors = listOf(tokens.hairlineTop, tokens.hairlineBottom)
    )
    val base = this
        .clip(shape)
        .background(tokens.glassOverlay, shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
    return if (highVisualEffects && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.blur(radius = 16.dp)
    } else {
        base
    }
}`,
  ambient: `object AmbientPaletteEngine {
    private val cache = LruCache<String, AmbientSwatch>(64)

    suspend fun extract(
        context: Context,
        videoId: String,
        thumbnailUrl: String
    ): AmbientSwatch {
        cache.get(videoId)?.let { return it }
        return withContext(Dispatchers.Default) {
            // Sample vibrant + mutedDark swatches and cache by videoId
            computeSwatch(bmp).also { cache.put(videoId, it) }
        }
    }
}`
};

const codeBlock = document.querySelector("#codeBlock code");
const tabs = document.querySelectorAll(".code-tab");
tabs.forEach((tab) => {
  tab.addEventListener("click", () => {
    tabs.forEach((t) => {
      t.classList.remove("active");
      t.setAttribute("aria-selected", "false");
    });
    tab.classList.add("active");
    tab.setAttribute("aria-selected", "true");
    if (codeBlock) codeBlock.textContent = SNIPPETS[tab.dataset.tab] || "";
  });
});

const copyBtn = document.getElementById("copyCodeBtn");
if (copyBtn && codeBlock) {
  copyBtn.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(codeBlock.textContent || "");
      copyBtn.textContent = "Copied!";
      setTimeout(() => { copyBtn.textContent = "Copy"; }, 1600);
    } catch {
      copyBtn.textContent = "Select & Copy";
    }
  });
}

const menuToggle = document.getElementById("menuToggle");
const navLinks = document.getElementById("navLinks");
if (menuToggle && navLinks) {
  menuToggle.addEventListener("click", () => {
    const open = navLinks.classList.toggle("open");
    menuToggle.setAttribute("aria-expanded", String(open));
  });
  navLinks.querySelectorAll("a").forEach((a) => {
    a.addEventListener("click", () => {
      navLinks.classList.remove("open");
      menuToggle.setAttribute("aria-expanded", "false");
    });
  });
}
