package com.example.data.remote

object CatalogueFeedConfig {
    const val GITHUB_OWNER = "shrishailpujeri369-beep"
    const val GITHUB_REPO = "new-quotqtion-2w"
    const val GITHUB_BRANCH = "main"

    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/$GITHUB_BRANCH/catalogue/catalogue_manifest.json"

    const val CATALOGUE_URL =
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/$GITHUB_BRANCH/catalogue/svanam_two_wheeler_catalogue.json"

    const val SYNC_INTERVAL_DAYS = 15L
    const val FIFTEEN_DAYS_MILLIS = 15L * 24L * 60L * 60L * 1000L
    const val UNIQUE_PERIODIC_WORK_NAME = "svanam_periodic_catalogue_update"
}
