package wardhani.galuh.project_griyarias.data

enum class ChatRole {
    USER, MODEL_AI
}

data class Chat(
    val message: String,
    val role: ChatRole,
    val timeStamp: Long = System.currentTimeMillis()
)