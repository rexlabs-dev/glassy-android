package com.glassy.keyboard.core

/** A basic, fixed emoji set. The label of each category is its first emoji. */
object Emoji {
    private fun list(s: String) = s.split(' ')

    val categories: List<List<String>> = listOf(
        list("😀 😃 😄 😁 😆 😅 😂 🤣 😊 🙂 😉 😍 🥰 😘 😋 😜 🤪 🤗 🤭 🤔 🤐 😐 😑 😶 😏 😒 🙄 😬 😌 😔 😪 😴 😷 🤒 🤢 🤮 🥵 🥶 😵 🤯 🥳 😎 🤓 😕 😟 🙁 😮 😲 😳 🥺 😢 😭 😱 😖 😞 😓 😩 😤 😡 🤬"),
        list("👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 👋 🤝 🙏 👏 🙌 🤲 💪 👊 ✊ ❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💔 💕 💖 💯 🔥 ✨ ⭐ 🎉"),
        list("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🦆 🦉 🐺 🐴 🦄 🐝 🦋 🐢 🐍 🐙 🐠 🐬 🐳 🌵 🌲 🌴 🌱 🍀 🌸 🌹 🌻 🌙 ☀️ ☁️ 🌧️ 🌈"),
        list("🍎 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥑 🍅 🌶️ 🌽 🥕 🍞 🧀 🍗 🍔 🍟 🍕 🌭 🍜 🍝 🍣 🍚 🍛 🍤 🍦 🍩 🍪 🎂 🍫 🍬 ☕ 🍵 🥤 🧃"),
        list("⚽ 🏀 🏐 🎾 🏸 🎮 🎲 🎯 🎸 🎧 🎤 🎬 📷 📱 💻 ⌚ 💡 🔑 🔒 📚 ✏️ 📌 📎 ✂️ 💰 🎁 🚗 🏍️ 🚲 🚌 ✈️ 🚀 🚢 🏠 🏫 🏥 🕌 ⛪ 🇮🇩 ✅ ❌ ❓ ❗"),
    )
}
