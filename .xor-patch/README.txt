TikTok XOR — pull refresh + settings cards patch
Target branch: feature/premium-settings-redesign

Changes:
1) LogoLoader ignores the initial visible spinner cycle, then shows the selected XOR loading style on each later visible cycle until the spinner becomes hidden.
2) Rows inside opened settings categories/search results become separate Liquid Glass cards. The main overview keeps its current grouped cards and existing card-break rules.

Apply from repository root:
  git apply --check TikTokXOR-refresh-settings.patch
  git apply TikTokXOR-refresh-settings.patch

Then review:
  git diff --check
  git diff --stat

Build/test before committing. If git apply reports an index/hash mismatch, do not force it; fetch the current branch and reconcile the patch.
