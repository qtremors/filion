package dev.qtremors.filion.viewer

enum class ModelViewerControl {
    None,
    Zoom,
    Brightness,
    Background,
    AutoRotate
}

enum class ModelViewerBackground {
    Theme,
    White,
    Black
}

enum class CameraAnglePreset(val rotationX: Float, val rotationY: Float) {
    Front(0f, 0f),
    Side(0f, 90f),
    Top(90f, 0f),
    Iso(25f, 35f)
}

data class ModelViewerState(
    val uiVisible: Boolean = true,
    val infoVisible: Boolean = false,
    val activeControl: ModelViewerControl = ModelViewerControl.None,
    val autoRotate: Boolean = false,
    val autoRotateSpeed: Float = 15f,
    val playAnimation: Boolean = true,
    val activeAnimationIndex: Int = 0,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoomScale: Float = 1f,
    val lightBrightness: Float = 1f,
    val lightAzimuthDeg: Float = 45f,
    val lightPreset: StudioLightPreset = StudioLightPreset.Neutral,
    val backgroundMode: ModelViewerBackground = ModelViewerBackground.Theme,
    val meshMaterial: MeshMaterialPreset = MeshMaterialPreset.Slate,
    val renderMode: MeshRenderMode = MeshRenderMode.Solid,
    val showGroundGrid: Boolean = false,
    val showDimensionsHud: Boolean = false,
    val showcaseMode: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null
)
