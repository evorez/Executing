# Fixture: unrepairable defect

`R.drawable.ic_missing` exists nowhere and is not close to `ic_ok`, so neither repair strategy
applies. The pipeline must stop at `needs_human` rather than invent a fix — this is the negative
control for `scripts/fixtures/broken-res-ref/`.
