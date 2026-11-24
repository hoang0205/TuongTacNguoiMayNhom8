package vn.edu.uet.learning.ui

internal enum class GameKind(val label: String, val badge: String, val description: String) {
    BUILD("Ghép chữ", "a + b", "Chạm các mảnh theo đúng thứ tự để ghép từ."),
    CARDS("Thẻ chữ", "Aa", "Lật thẻ để xem nghĩa của từ và đọc câu ví dụ."),
    SPELL("Điền chữ", "a…", "Chọn phần chữ còn thiếu để hoàn thành từ.")
}

internal data class WordPuzzle(val clue: String, val answer: List<String>, val pieces: List<String>)
internal data class WordCard(val word: String, val meaning: String, val example: String)
internal data class SpellingPuzzle(
    val sentence: String,
    val choices: List<String>,
    val missing: String,
    val explanation: String
)

internal data class GameTopic(
    val title: String,
    val puzzles: List<WordPuzzle>,
    val cards: List<WordCard>,
    val spelling: List<SpellingPuzzle>
) {
    fun rounds(kind: GameKind) = when (kind) {
        GameKind.BUILD -> puzzles.size
        GameKind.CARDS -> cards.size
        GameKind.SPELL -> spelling.size
    }
}

// Chủ điểm tham chiếu Tiếng Việt 3, tập một, bộ Kết nối tri thức với cuộc sống.
// https://api.iseebooks.vn/upload/Tap%20huan/Bo%20ket%20noi/Lop%203/Tieng%20viet/TLGV.pdf
// Gợi ý, câu ví dụ và phương án là nội dung tự biên soạn.
internal val gameTopics = listOf(
    GameTopic(
        "Những trải nghiệm thú vị",
        listOf(
            WordPuzzle("Hoạt động đưa con diều bay lên nhờ gió.", listOf("thả", "diều"), listOf("diều", "cá", "thả")),
            WordPuzzle("Đi tìm hiểu một điều hay ở nơi mình chưa biết.", listOf("khám", "phá"), listOf("phá", "khám", "nghỉ"))
        ),
        listOf(
            WordCard("Háo hức", "Rất mong chờ vì vui và thích thú.", "Minh háo hức chờ chuyến đi bằng tàu hỏa."),
            WordCard("Kỉ niệm", "Điều đã qua mà mình còn nhớ.", "Bức ảnh giữ lại một kỉ niệm vui của lớp em.")
        ),
        listOf(
            SpellingPuzzle("Bên bờ ao, Hà ngồi __âu cá.", listOf("k", "c"), "c", "Trước âm â trong “câu”, em viết c."),
            SpellingPuzzle("Tối về, Hà __ể cho bố nghe chuyện ở bờ ao.", listOf("c", "k"), "k", "Trước âm ê trong “kể”, em viết k.")
        )
    ),
    GameTopic(
        "Cổng trường rộng mở",
        listOf(
            WordPuzzle("Nơi có nhiều sách để đọc hoặc mượn.", listOf("thư", "viện"), listOf("viện", "lớp", "thư")),
            WordPuzzle("Vật bằng kính giúp nhìn chữ nhỏ rõ hơn.", listOf("kính", "lúp"), listOf("lúp", "kính", "bút"))
        ),
        listOf(
            WordCard("Chăm chú", "Tập trung vào việc đang làm hoặc điều đang nghe.", "Linh chăm chú nghe cô hướng dẫn cách gấp giấy."),
            WordCard("Nội quy", "Những điều mọi người ở một nơi cần làm theo.", "Nội quy thư viện nhắc chúng em nói nhỏ.")
        ),
        listOf(
            SpellingPuzzle("Lan cất lá thư vào __ăn bàn.", listOf("ngh", "ng"), "ng", "“Ngăn” có âm ă nên dùng ng."),
            SpellingPuzzle("Cả lớp im lặng __e bạn đọc.", listOf("ng", "ngh"), "ngh", "“Nghe” có âm e nên dùng ngh.")
        )
    ),
    GameTopic(
        "Mái nhà yêu thương",
        listOf(
            WordPuzzle("Bữa ăn có mọi người trong nhà cùng ngồi ăn.", listOf("bữa", "cơm", "nhà"), listOf("nhà", "cơm", "sách", "bữa")),
            WordPuzzle("Cùng nhau làm để giúp người khác bớt việc.", listOf("đỡ", "đần"), listOf("đần", "đỡ", "đi"))
        ),
        listOf(
            WordCard("Sum họp", "Gặp gỡ và quây quần đông đủ.", "Tối cuối tuần, cả nhà sum họp bên bàn ăn."),
            WordCard("Chăm sóc", "Để ý và giúp ai đó khỏe mạnh hơn hoặc chăm cho cây, con vật lớn lên.", "Em chăm sóc chậu hoa bằng cách tưới nước mỗi sáng.")
        ),
        listOf(
            SpellingPuzzle("Chị __ấp quần áo rồi cất vào tủ.", listOf("gh", "g"), "g", "“Gấp” có âm â nên dùng g."),
            SpellingPuzzle("Em __é phòng ông để chúc ông ngủ ngon.", listOf("g", "gh"), "gh", "“Ghé” có âm e nên dùng gh.")
        )
    ),
    GameTopic(
        "Cộng đồng gắn bó",
        listOf(
            WordPuzzle("Người sống ở gần nhà mình.", listOf("hàng", "xóm"), listOf("xóm", "bạn", "hàng")),
            WordPuzzle("Giữ đường phố không có rác bằng cách cùng nhau dọn dẹp.", listOf("giữ", "gìn", "vệ", "sinh"), listOf("vệ", "sinh", "giữ", "gìn"))
        ),
        listOf(
            WordCard("Chung tay", "Góp sức cùng nhau làm một việc.", "Các bạn chung tay gom rác sau buổi sinh hoạt."),
            WordCard("Nhường nhịn", "Sẵn lòng nhường điều gì đó cho người khác để hòa thuận.", "Hai em nhường nhịn nhau khi cùng chơi bộ xếp hình.")
        ),
        listOf(
            SpellingPuzzle("Bác hàng xóm __úp em dắt xe qua đoạn đường dốc.", listOf("d", "gi", "r"), "gi", "Tiếng “giúp” viết với gi."),
            SpellingPuzzle("Em bỏ __ác vào thùng bên lối đi.", listOf("gi", "r", "d"), "r", "Tiếng “rác” viết với r.")
        )
    )
)
