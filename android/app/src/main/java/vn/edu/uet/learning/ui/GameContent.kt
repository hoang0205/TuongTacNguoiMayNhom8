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
            WordPuzzle("Đi tìm hiểu một điều hay ở nơi mình chưa biết.", listOf("khám", "phá"), listOf("phá", "khám", "nghỉ")),
            WordPuzzle("Vật giúp ta xác định các hướng.", listOf("la", "bàn"), listOf("bàn", "kim", "la")),
            WordPuzzle("Hoạt động đi dưới nước bằng sức của tay và chân.", listOf("bơi", "lội"), listOf("bay", "lội", "bơi")),
            WordPuzzle("Đồ dùng đeo sau lưng để mang theo vật dụng.", listOf("ba", "lô"), listOf("lô", "túi", "ba")),
            WordPuzzle("Việc căng lều để ở ngoài trời.", listOf("cắm", "trại"), listOf("vườn", "trại", "cắm"))
        ),
        listOf(
            WordCard("Háo hức", "Rất mong chờ vì vui và thích thú.", "Minh háo hức chờ chuyến đi bằng tàu hỏa."),
            WordCard("Kỉ niệm", "Điều đã qua mà mình còn nhớ.", "Bức ảnh giữ lại một kỉ niệm vui của lớp em."),
            WordCard("Tò mò", "Muốn biết thêm về một điều còn lạ.", "Thấy chiếc vỏ ốc xoắn, Hà tò mò nhặt lên xem."),
            WordCard("Lấp lánh", "Sáng thành từng đốm nhỏ lúc hiện lúc mất.", "Nắng làm những giọt sương lấp lánh."),
            WordCard("Lối mòn", "Đường nhỏ hình thành do nhiều người đi qua.", "Ông dẫn em theo lối mòn lên đồi."),
            WordCard("Chập chững", "Bước đi chưa thật vững.", "Em bé chập chững bước trên cát."),
            WordCard("Quan sát", "Nhìn kĩ để nhận ra đặc điểm của sự vật.", "Em quan sát con cua bò ngang."),
            WordCard("Rì rào", "Có tiếng nhỏ và đều, lúc gần lúc xa.", "Sóng rì rào bên bờ biển.")
        ),
        listOf(
            SpellingPuzzle("Bên bờ ao, Hà ngồi __âu cá.", listOf("k", "c"), "c", "Trước âm â trong “câu”, em viết c."),
            SpellingPuzzle("Tối về, Hà __ể cho bố nghe chuyện ở bờ ao.", listOf("c", "k"), "k", "Trước âm ê trong “kể”, em viết k."),
            SpellingPuzzle("Nam chèo __uyền trên hồ.", listOf("t", "th"), "th", "“Thuyền” bắt đầu bằng th."),
            SpellingPuzzle("Mẹ trải tấm __iếu dưới bóng cây.", listOf("ch", "tr"), "ch", "Tấm dùng để ngồi trải trên đất gọi là “chiếu”."),
            SpellingPuzzle("Hà nhìn thấy cầu __ồng sau mưa.", listOf("d", "v"), "v", "Tên dải màu sau mưa viết là “cầu vồng”."),
            SpellingPuzzle("Trời tối, cả nhà ngắm __ăng.", listOf("tr", "ch"), "tr", "Em viết “trăng” khi nói về mặt trăng.")
        )
    ),
    GameTopic(
        "Cổng trường rộng mở",
        listOf(
            WordPuzzle("Nơi có nhiều sách để đọc hoặc mượn.", listOf("thư", "viện"), listOf("viện", "lớp", "thư")),
            WordPuzzle("Vật bằng kính giúp nhìn chữ nhỏ rõ hơn.", listOf("kính", "lúp"), listOf("lúp", "kính", "bút")),
            WordPuzzle("Vật bằng giấy dùng để đựng thư trước khi gửi.", listOf("phong", "bì"), listOf("bì", "thư", "phong")),
            WordPuzzle("Đồ dùng giúp kẻ một đường thẳng.", listOf("thước", "kẻ"), listOf("mực", "kẻ", "thước")),
            WordPuzzle("Cuốn sách giải thích nghĩa của từ.", listOf("từ", "điển"), listOf("điển", "bút", "từ")),
            WordPuzzle("Việc chia sẻ ý kiến để cùng hiểu một vấn đề.", listOf("thảo", "luận"), listOf("đọc", "luận", "thảo"))
        ),
        listOf(
            WordCard("Chăm chú", "Tập trung vào việc đang làm hoặc điều đang nghe.", "Linh chăm chú nghe cô hướng dẫn cách gấp giấy."),
            WordCard("Nội quy", "Những điều mọi người ở một nơi cần làm theo.", "Nội quy thư viện nhắc chúng em nói nhỏ."),
            WordCard("Thời khóa biểu", "Bảng cho biết các môn học theo từng buổi.", "Tối nay em xem thời khóa biểu để soạn cặp."),
            WordCard("Tra cứu", "Tìm thông tin trong sách hoặc tài liệu.", "Minh tra cứu nghĩa của từ bằng từ điển."),
            WordCard("Phát biểu", "Nói cho mọi người biết ý kiến của mình.", "Em giơ tay xin phát biểu."),
            WordCard("Nắn nót", "Làm cẩn thận từng nét một.", "Hà nắn nót viết tên lên nhãn vở."),
            WordCard("Hợp tác", "Cùng làm để hoàn thành một việc.", "Hai bạn hợp tác vẽ bản đồ lớp học."),
            WordCard("Sôi nổi", "Hào hứng tham gia và trao đổi.", "Nhóm em thảo luận rất sôi nổi.")
        ),
        listOf(
            SpellingPuzzle("Lan cất lá thư vào __ăn bàn.", listOf("ngh", "ng"), "ng", "“Ngăn” có âm ă nên dùng ng."),
            SpellingPuzzle("Cả lớp im lặng __e bạn đọc.", listOf("ng", "ngh"), "ngh", "“Nghe” có âm e nên dùng ngh."),
            SpellingPuzzle("Bình viết tên mình bằng bút __ực.", listOf("m", "n"), "m", "Chất lỏng dùng để viết gọi là “mực”."),
            SpellingPuzzle("Cô giáo mở __uyển sách tranh.", listOf("k", "q"), "q", "Từ chỉ một cuốn sách viết là “quyển”."),
            SpellingPuzzle("Lan lau sạch chiếc __ảng đen.", listOf("b", "p"), "b", "Đồ dùng để cô viết phấn gọi là “bảng”."),
            SpellingPuzzle("Chúng em xếp sách lên __ệ.", listOf("c", "k"), "k", "Trước ê trong “kệ”, em dùng k.")
        )
    ),
    GameTopic(
        "Mái nhà yêu thương",
        listOf(
            WordPuzzle("Bữa ăn có mọi người trong nhà cùng ngồi ăn.", listOf("bữa", "cơm", "nhà"), listOf("nhà", "cơm", "sách", "bữa")),
            WordPuzzle("Cùng nhau làm để giúp người khác bớt việc.", listOf("đỡ", "đần"), listOf("đần", "đỡ", "đi")),
            WordPuzzle("Việc dùng kim và chỉ gắn lại chỗ rách trên áo.", listOf("khâu", "vá"), listOf("vá", "đan", "khâu")),
            WordPuzzle("Nơi cả nhà thường chuẩn bị bữa ăn.", listOf("gian", "bếp"), listOf("sân", "bếp", "gian")),
            WordPuzzle("Đồ dùng mềm để kê đầu khi ngủ.", listOf("cái", "gối"), listOf("gối", "chăn", "cái")),
            WordPuzzle("Việc dùng chổi làm sạch nền nhà.", listOf("quét", "nhà"), listOf("lau", "nhà", "quét"))
        ),
        listOf(
            WordCard("Sum họp", "Gặp gỡ và quây quần đông đủ.", "Tối cuối tuần, cả nhà sum họp bên bàn ăn."),
            WordCard("Chăm sóc", "Để ý và giúp ai đó khỏe mạnh hơn hoặc chăm cho cây, con vật lớn lên.", "Em chăm sóc chậu hoa bằng cách tưới nước mỗi sáng."),
            WordCard("Ân cần", "Quan tâm đến người khác qua từng việc nhỏ.", "Bố ân cần đắp chăn cho em."),
            WordCard("Quây quần", "Tụ lại gần nhau một cách thân mật.", "Chúng em quây quần bên bà nghe kể chuyện."),
            WordCard("Nhớ nhung", "Thường nghĩ đến người hoặc nơi mình yêu quý khi ở xa.", "Xa nhà, Lan nhớ nhung căn bếp của bà."),
            WordCard("Dịu dàng", "Nhẹ nhàng trong lời nói hoặc cử chỉ.", "Mẹ dịu dàng chải tóc cho em."),
            WordCard("Thăm hỏi", "Đến thăm hoặc hỏi tin để biết tình hình của ai đó.", "Cả nhà đến thăm hỏi ông khi ông bị ốm."),
            WordCard("Ngăn nắp", "Sắp xếp gọn gàng, đúng chỗ.", "Em xếp dép ngăn nắp bên cửa.")
        ),
        listOf(
            SpellingPuzzle("Chị __ấp quần áo rồi cất vào tủ.", listOf("gh", "g"), "g", "“Gấp” có âm â nên dùng g."),
            SpellingPuzzle("Em __é phòng ông để chúc ông ngủ ngon.", listOf("g", "gh"), "gh", "“Ghé” có âm e nên dùng gh."),
            SpellingPuzzle("Em rót __ước mời bà.", listOf("l", "n"), "n", "Trong “nước uống”, tiếng “nước” bắt đầu bằng n."),
            SpellingPuzzle("Bố treo áo lên chiếc __óc.", listOf("m", "n"), "m", "Vật dùng để treo áo gọi là “móc”."),
            SpellingPuzzle("Bà ngồi trên __ế gỗ.", listOf("g", "gh"), "gh", "Trước ê trong “ghế”, em dùng gh."),
            SpellingPuzzle("Chị mở __ửa sổ cho thoáng.", listOf("c", "k"), "c", "Trong “cửa sổ”, tiếng “cửa” bắt đầu bằng c.")
        )
    ),
    GameTopic(
        "Cộng đồng gắn bó",
        listOf(
            WordPuzzle("Người sống ở gần nhà mình.", listOf("hàng", "xóm"), listOf("xóm", "bạn", "hàng")),
            WordPuzzle("Giữ đường phố không có rác bằng cách cùng nhau dọn dẹp.", listOf("giữ", "gìn", "vệ", "sinh"), listOf("vệ", "sinh", "giữ", "gìn")),
            WordPuzzle("Nơi gửi và nhận thư, bưu phẩm.", listOf("bưu", "điện"), listOf("điện", "xe", "bưu")),
            WordPuzzle("Lối đi dành cho người đi bộ ở hai bên đường.", listOf("vỉa", "hè"), listOf("cầu", "hè", "vỉa")),
            WordPuzzle("Việc đứng nối tiếp nhau để chờ đến lượt.", listOf("xếp", "hàng"), listOf("hàng", "ghế", "xếp")),
            WordPuzzle("Nơi có nhiều cây, ghế ngồi và lối đi để mọi người dạo chơi.", listOf("công", "viên"), listOf("chợ", "viên", "công"))
        ),
        listOf(
            WordCard("Chung tay", "Góp sức cùng nhau làm một việc.", "Các bạn chung tay gom rác sau buổi sinh hoạt."),
            WordCard("Nhường nhịn", "Sẵn lòng nhường điều gì đó cho người khác để hòa thuận.", "Hai em nhường nhịn nhau khi cùng chơi bộ xếp hình."),
            WordCard("Tình nguyện", "Tự mình nhận làm việc có ích cho người khác.", "Anh em tình nguyện trồng cây ở sân chung."),
            WordCard("Góp sức", "Thêm công sức của mình vào việc chung.", "Từng gia đình góp sức sửa lại sân chơi."),
            WordCard("Thân thiện", "Gần gũi và dễ làm quen.", "Bác hàng xóm chào em bằng nụ cười thân thiện."),
            WordCard("Giúp đỡ", "Làm điều gì đó để người khác bớt khó khăn.", "Các bạn giúp đỡ nhau khi dọn lớp."),
            WordCard("Kiên nhẫn", "Bình tĩnh chờ hoặc tiếp tục làm dù mất thời gian.", "Em kiên nhẫn chờ tới lượt lấy nước."),
            WordCard("Chia sẻ", "Cho người khác cùng dùng hoặc cùng biết điều gì.", "Mai chia sẻ hộp bút màu với bạn.")
        ),
        listOf(
            SpellingPuzzle("Bác hàng xóm __úp em dắt xe qua đoạn đường dốc.", listOf("d", "gi", "r"), "gi", "Tiếng “giúp” viết với gi."),
            SpellingPuzzle("Em bỏ __ác vào thùng bên lối đi.", listOf("gi", "r", "d"), "r", "Tiếng “rác” viết với r."),
            SpellingPuzzle("Mọi người cùng __ồng cây ven đường.", listOf("tr", "ch"), "tr", "Khi đặt cây xuống đất để cây lớn lên, em viết “trồng”."),
            SpellingPuzzle("Em nhặt tờ __ấy bỏ vào thùng.", listOf("d", "gi"), "gi", "Vật liệu dùng để viết gọi là “giấy”."),
            SpellingPuzzle("Các bạn giúp bác __ẩy xe.", listOf("đ", "d"), "đ", "Dùng sức làm xe tiến tới là “đẩy xe”."),
            SpellingPuzzle("Trẻ em vui chơi trong __ân chung.", listOf("x", "s"), "s", "Khoảng đất trống để vui chơi gọi là “sân”.")
        )
    )
)
