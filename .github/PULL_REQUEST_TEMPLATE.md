## Summary

<!-- Briefly describe what this PR changes and why. -->

## Related Issues

<!-- e.g. Fixes #123 -->

## Testing

- [ ] `./gradlew :core:test :designsystem:desktopTest :desktop:test -PexcludeAndroid=true` passes
- [ ] `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest` passes (if touching Android or shared modules)
- [ ] Manually tested affected UI / runtime flows (if applicable)

## Checklist

- [ ] Changes stay focused and follow GPL-3.0 open-source guidelines
- [ ] No secrets, tokens, or proprietary cloud dependencies introduced
- [ ] Web Admin changes pass `WebAdminAssetIntegrityTest` (tokens in `blockforge-m3-tokens.css`, no em/en-dashes)
- [ ] I reviewed every line of code in this PR (including any AI-assisted changes per `AI.md`)
