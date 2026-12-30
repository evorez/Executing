package `in`.evorez.executing

/**
 * A deliberately broken fixture. It is never compiled and never shipped: it exists so the pipeline
 * can be proven end to end against a real gate without touching one line of `app/`.
 *
 * `a11y_clsoe` does not exist; the resource file defines `a11y_close`. That single typo is the
 * defect the recovery loop has to find and fix.
 */
object Fixture {
    const val TITLE = R.string.fixture_title
    const val CLOSE = R.string.a11y_clsoe
}
