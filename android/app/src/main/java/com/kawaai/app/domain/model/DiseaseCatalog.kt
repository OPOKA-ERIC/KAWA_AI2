package com.kawaai.app.domain.model

data class DiseaseInfo(
    val className: String,
    val diseaseCode: String,
    val displayName: String,
    val scientificName: String,
    val description: String,
    val severity: String,
    val isHealthy: Boolean,
)

/**
 * The class order is fixed by the training notebook:
 * ["cerscospora", "healthy", "leaf_rust", "phoma"].
 * Do not reorder — model output indices map to this list.
 */
object DiseaseCatalog {

    val classNames = listOf("cerscospora", "healthy", "leaf_rust", "phoma")

    private val diseases = listOf(
        DiseaseInfo(
            className = "cerscospora",
            diseaseCode = "cercospora",
            displayName = "Cercospora Leaf Spot",
            scientificName = "Cercospora coffeicola",
            description = "Brown spots with grey centres and yellow halos. It thrives in humid, shaded, nutrient-poor plots and can cause premature leaf drop.",
            severity = "Moderate",
            isHealthy = false,
        ),
        DiseaseInfo(
            className = "healthy",
            diseaseCode = "healthy",
            displayName = "Healthy Leaf",
            scientificName = "—",
            description = "No disease pattern was detected. Keep monitoring leaves, maintain nutrition, and keep the canopy open for airflow.",
            severity = "None",
            isHealthy = true,
        ),
        DiseaseInfo(
            className = "leaf_rust",
            diseaseCode = "coffee_leaf_rust",
            displayName = "Coffee Leaf Rust",
            scientificName = "Hemileia vastatrix",
            description = "Yellow-orange powdery spots on the underside of leaves. Severe infections reduce photosynthesis and cause heavy yield loss.",
            severity = "High",
            isHealthy = false,
        ),
        DiseaseInfo(
            className = "phoma",
            diseaseCode = "phoma",
            displayName = "Phoma Leaf Spot",
            scientificName = "Phoma tarda",
            description = "Dark brown lesions, often with a target-like ring, that spread from leaf margins and can defoliate branches.",
            severity = "Moderate",
            isHealthy = false,
        ),
    )

    fun forClassName(className: String): DiseaseInfo? = diseases.firstOrNull { it.className == className }

    fun forDiseaseCode(code: String): DiseaseInfo? = diseases.firstOrNull { it.diseaseCode == code }

    fun forIndex(index: Int): DiseaseInfo? = diseases.getOrNull(index)

    fun displayName(className: String): String = forClassName(className)?.displayName ?: className
}

fun confidenceBandFor(probability: Float): ConfidenceBand = when {
    probability >= 0.75f -> ConfidenceBand.HIGH
    probability >= 0.60f -> ConfidenceBand.MODERATE
    else -> ConfidenceBand.INCONCLUSIVE
}
