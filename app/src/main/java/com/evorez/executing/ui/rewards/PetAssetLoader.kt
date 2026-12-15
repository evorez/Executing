package com.evorez.executing.ui.rewards

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage

@Immutable
data class ResolvedPetStageAsset(
    val assetPath: String,
    val isBabyFallback: Boolean
)

/**
 * Resolves still WebP pet assets from `assets/pets/<species>/<stage>.webp` (and optional `_cutout.webp`).
 * Dropping a new `<stage>.webp` file in `assets/pets/<species>/` automatically overrides the Baby fallback
 * with zero code changes required.
 */
object PetAssetLoader {

    fun candidateAssetPaths(
        species: PetSpeciesId,
        stage: PetStage,
        preferCutout: Boolean
    ): List<String> {
        val folder = "pets/${species.assetFolder}"
        val stageWebp = "$folder/${stage.assetKey}.webp"
        val babyWebp = "$folder/${PetStage.BABY.assetKey}.webp"
        val stageCutout = "$folder/${stage.assetKey}_cutout.webp"
        val babyCutout = "$folder/${PetStage.BABY.assetKey}_cutout.webp"

        return if (preferCutout) {
            buildList {
                add(stageCutout)
                if (stage != PetStage.BABY) {
                    // If a new stage WebP is dropped later (with transparency), allow using it directly
                    add(stageWebp)
                }
                add(babyCutout)
                add(babyWebp)
            }.distinct()
        } else {
            listOf(stageWebp, babyWebp).distinct()
        }
    }

    fun resolveAsset(
        assetManager: AssetManager,
        species: PetSpeciesId,
        stage: PetStage,
        preferCutout: Boolean
    ): ResolvedPetStageAsset {
        val folder = "pets/${species.assetFolder}"
        val existing = runCatching { assetManager.list(folder)?.toSet().orEmpty() }.getOrDefault(emptySet())
        val candidates = candidateAssetPaths(species, stage, preferCutout)
        val matched = candidates.firstOrNull { path ->
            val fileName = path.substringAfterLast('/')
            fileName in existing
        } ?: candidates.last()

        val usedBabyFile = matched.endsWith("/${PetStage.BABY.assetKey}.webp") ||
            matched.endsWith("/${PetStage.BABY.assetKey}_cutout.webp")
        val isBabyFallback = stage != PetStage.BABY && usedBabyFile
        return ResolvedPetStageAsset(
            assetPath = matched,
            isBabyFallback = isBabyFallback
        )
    }

    fun decodeBitmap(assetManager: AssetManager, assetPath: String): ImageBitmap? {
        return runCatching {
            assetManager.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

@Composable
fun rememberPetStageImage(
    species: PetSpeciesId,
    stage: PetStage,
    preferCutout: Boolean
): Pair<ResolvedPetStageAsset, ImageBitmap?> {
    val context = LocalContext.current
    val resolved = remember(species, stage, preferCutout) {
        PetAssetLoader.resolveAsset(
            assetManager = context.assets,
            species = species,
            stage = stage,
            preferCutout = preferCutout
        )
    }
    val bitmap = remember(resolved.assetPath) {
        PetAssetLoader.decodeBitmap(context.assets, resolved.assetPath)
    }
    return resolved to bitmap
}
