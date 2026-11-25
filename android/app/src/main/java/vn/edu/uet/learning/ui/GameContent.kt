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
            WordPuzzle("Việc căng lều để ở ngoài trời.", listOf("cắm", "trại"), listOf("vườn", "trại", "cắm")),
            WordPuzzle("Chiếc vòng nổi để người tập bơi bám vào.", listOf("phao", "bơi"), listOf("bơi", "nổi", "phao")),
            WordPuzzle("Vạch ranh giới em nhìn thấy ở xa, nơi bầu trời như chạm mặt biển.", listOf("chân", "trời"), listOf("mây", "trời", "chân")),
            WordPuzzle("Dụng cụ có hai ống ngắm để nhìn vật ở xa.", listOf("ống", "nhòm"), listOf("nhòm", "kính", "ống")),
            WordPuzzle("Chiếc túi vải dài để chui vào ngủ khi cắm trại.", listOf("túi", "ngủ"), listOf("gối", "ngủ", "túi")),
            WordPuzzle("Việc ngồi trên yên và đạp bàn đạp để hai bánh xe lăn.", listOf("đạp", "xe"), listOf("xe", "đi", "đạp")),
            WordPuzzle("Cuốn sổ để ghi lại những chuyện xảy ra mỗi ngày.", listOf("nhật", "kí"), listOf("kí", "vở", "nhật"))
        ),
        listOf(
            WordCard("Háo hức", "Rất mong chờ vì vui và thích thú.", "Minh háo hức chờ chuyến đi bằng tàu hỏa."),
            WordCard("Kỉ niệm", "Điều đã qua mà mình còn nhớ.", "Bức ảnh giữ lại một kỉ niệm vui của lớp em."),
            WordCard("Tò mò", "Muốn biết thêm về một điều còn lạ.", "Thấy chiếc vỏ ốc xoắn, Hà tò mò nhặt lên xem."),
            WordCard("Lấp lánh", "Sáng thành từng đốm nhỏ lúc hiện lúc mất.", "Nắng làm những giọt sương lấp lánh."),
            WordCard("Lối mòn", "Đường nhỏ hình thành do nhiều người đi qua.", "Ông dẫn em theo lối mòn lên đồi."),
            WordCard("Chập chững", "Bước đi chưa thật vững.", "Em bé chập chững bước trên cát."),
            WordCard("Quan sát", "Nhìn kĩ để nhận ra đặc điểm của sự vật.", "Em quan sát con cua bò ngang."),
            WordCard("Rì rào", "Có tiếng nhỏ và đều, lúc gần lúc xa.", "Sóng rì rào bên bờ biển."),
            WordCard("Bình minh", "Lúc mặt trời vừa mọc.", "Cả nhà thức sớm để ngắm bình minh trên biển."),
            WordCard("Hoàng hôn", "Lúc mặt trời lặn, ngày sắp hết.", "Khi hoàng hôn buông xuống, đoàn thuyền đã về bờ."),
            WordCard("Róc rách", "Tiếng nước chảy nhẹ và liên tục.", "Khe nước nhỏ chảy róc rách sau lều."),
            WordCard("Vỏ sò", "Lớp vỏ cứng bao bên ngoài con sò.", "Mai tìm thấy một chiếc vỏ sò có nhiều đường vân."),
            WordCard("Nhấp nhô", "Chỗ nhô lên, chỗ hạ xuống nối tiếp nhau.", "Những mái chèo nhấp nhô trên mặt hồ."),
            WordCard("Líu lo", "Có nhiều tiếng trong trẻo nối tiếp nhau.", "Bên suối, mấy chú chim hót líu lo."),
            WordCard("Thủy triều", "Hiện tượng nước biển dâng lên rồi rút xuống theo kì.", "Khi thủy triều rút, bãi cát lộ ra rộng hơn."),
            WordCard("Bỡ ngỡ", "Thấy lạ vì lần đầu gặp hoặc làm điều gì đó.", "Lần đầu bước lên thuyền, Hà còn bỡ ngỡ.")
        ),
        listOf(
            SpellingPuzzle("Bên bờ ao, Hà ngồi __âu cá.", listOf("k", "c"), "c", "Trước âm â trong “câu”, em viết c."),
            SpellingPuzzle("Tối về, Hà __ể cho bố nghe chuyện ở bờ ao.", listOf("c", "k"), "k", "Trước âm ê trong “kể”, em viết k."),
            SpellingPuzzle("Nam chèo __uyền trên hồ.", listOf("t", "th"), "th", "“Thuyền” bắt đầu bằng th."),
            SpellingPuzzle("Mẹ trải tấm __iếu dưới bóng cây.", listOf("ch", "tr"), "ch", "Tấm dùng để ngồi trải trên đất gọi là “chiếu”."),
            SpellingPuzzle("Hà nhìn thấy cầu __ồng sau mưa.", listOf("d", "v"), "v", "Tên dải màu sau mưa viết là “cầu vồng”."),
            SpellingPuzzle("Trời tối, cả nhà ngắm __ăng.", listOf("tr", "ch"), "tr", "Em viết “trăng” khi nói về mặt trăng."),
            SpellingPuzzle("Cả nhóm men theo dòng __uối nhỏ.", listOf("x", "s"), "s", "Dòng nước nhỏ chảy qua khe núi gọi là “suối”."),
            SpellingPuzzle("Bé in dấu chân trên bãi c__ ven biển.", listOf("át", "ác"), "át", "Hạt nhỏ trải dọc bờ biển là “cát”, kết thúc bằng t."),
            SpellingPuzzle("Cánh b__ trên con thuyền căng gió.", listOf("ờm", "uồm"), "uồm", "Cánh đón gió trên thuyền gọi là “buồm”, có vần uôm."),
            SpellingPuzzle("Trời vừa tạnh, lá cây còn đọng __ọt mưa.", listOf("d", "gi", "r"), "gi", "Một hạt nước nhỏ được gọi là “giọt”."),
            SpellingPuzzle("Bé vẽ những đám m__ trắng trên bầu trời.", listOf("ay", "ây"), "ây", "Đám “mây” có vần ây."),
            SpellingPuzzle("Đêm cắm trại, em dùng đèn p__ để soi đường.", listOf("in", "im"), "in", "Đèn cầm tay để soi đường là “đèn pin”.")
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
            WordPuzzle("Việc chia sẻ ý kiến để cùng hiểu một vấn đề.", listOf("thảo", "luận"), listOf("đọc", "luận", "thảo")),
            WordPuzzle("Nơi học sinh tập trung chào cờ ngoài trời.", listOf("sân", "trường"), listOf("trường", "lớp", "sân")),
            WordPuzzle("Cuốn vở có các ô vuông nhỏ để em tập viết.", listOf("vở", "ô", "li"), listOf("li", "vở", "bút", "ô")),
            WordPuzzle("Người phụ trách cho mượn và nhận lại sách ở thư viện.", listOf("thủ", "thư"), listOf("thư", "thầy", "thủ")),
            WordPuzzle("Tờ giấy nhỏ ghi tên em rồi dán lên bìa vở.", listOf("nhãn", "vở"), listOf("vở", "nhãn", "bàn")),
            WordPuzzle("Dụng cụ có cán và đầu lông mềm để tô màu nước.", listOf("cọ", "vẽ"), listOf("mực", "vẽ", "cọ")),
            WordPuzzle("Việc làm thí nghiệm hoặc tự tay làm theo bài đã học.", listOf("thực", "hành"), listOf("hành", "học", "thực"))
        ),
        listOf(
            WordCard("Chăm chú", "Tập trung vào việc đang làm hoặc điều đang nghe.", "Linh chăm chú nghe cô hướng dẫn cách gấp giấy."),
            WordCard("Nội quy", "Những điều mọi người ở một nơi cần làm theo.", "Nội quy thư viện nhắc chúng em nói nhỏ."),
            WordCard("Thời khóa biểu", "Bảng cho biết các môn học theo từng buổi.", "Tối nay em xem thời khóa biểu để soạn cặp."),
            WordCard("Tra cứu", "Tìm thông tin trong sách hoặc tài liệu.", "Minh tra cứu nghĩa của từ bằng từ điển."),
            WordCard("Phát biểu", "Nói cho mọi người biết ý kiến của mình.", "Em giơ tay xin phát biểu."),
            WordCard("Nắn nót", "Làm cẩn thận từng nét một.", "Hà nắn nót viết tên lên nhãn vở."),
            WordCard("Hợp tác", "Cùng làm để hoàn thành một việc.", "Hai bạn hợp tác vẽ bản đồ lớp học."),
            WordCard("Sôi nổi", "Hào hứng tham gia và trao đổi.", "Nhóm em thảo luận rất sôi nổi."),
            WordCard("Đọc thầm", "Đọc bằng mắt mà không phát ra tiếng.", "Cô cho cả lớp đọc thầm khổ thơ đầu."),
            WordCard("Lề vở", "Phần để trống dọc mép trang vở.", "Em viết ngày tháng bên cạnh lề vở."),
            WordCard("Mục lục", "Danh sách các phần trong sách cùng số trang tương ứng.", "Bình mở mục lục để tìm trang có bài thơ."),
            WordCard("Tựa đề", "Tên của một bài viết, cuốn sách hoặc tác phẩm.", "Em đọc tựa đề rồi đoán xem câu chuyện kể về ai."),
            WordCard("Tóm tắt", "Nêu lại những ý chính một cách ngắn gọn.", "Lan tóm tắt câu chuyện bằng ba câu."),
            WordCard("Sáng kiến", "Ý nghĩ mới giúp làm một việc tốt hơn.", "Nam có sáng kiến dùng hộp cũ làm ống bút."),
            WordCard("Trực nhật", "Làm những việc chung của lớp theo ngày được phân công.", "Hôm nay tổ em trực nhật nên đến sớm lau bảng."),
            WordCard("Nháp", "Làm thử trước khi viết hoặc làm bản chính.", "Minh viết nháp lời chúc rồi mới chép vào thiệp.")
        ),
        listOf(
            SpellingPuzzle("Lan cất lá thư vào __ăn bàn.", listOf("ngh", "ng"), "ng", "“Ngăn” có âm ă nên dùng ng."),
            SpellingPuzzle("Cả lớp im lặng __e bạn đọc.", listOf("ng", "ngh"), "ngh", "“Nghe” có âm e nên dùng ngh."),
            SpellingPuzzle("Bình viết tên mình bằng bút __ực.", listOf("m", "n"), "m", "Chất lỏng dùng để viết gọi là “mực”."),
            SpellingPuzzle("Cô giáo mở __uyển sách tranh.", listOf("k", "q"), "q", "Từ chỉ một cuốn sách viết là “quyển”."),
            SpellingPuzzle("Lan lau sạch chiếc __ảng đen.", listOf("b", "p"), "b", "Đồ dùng để cô viết phấn gọi là “bảng”."),
            SpellingPuzzle("Chúng em xếp sách lên __ệ.", listOf("c", "k"), "k", "Trước ê trong “kệ”, em dùng k."),
            SpellingPuzzle("Em đặt dấu __ấm ở cuối câu kể.", listOf("tr", "ch"), "ch", "Dấu nhỏ ở cuối câu kể là “dấu chấm”."),
            SpellingPuzzle("Cô dùng ph__ trắng viết lên bảng.", listOf("ấn", "ắn"), "ấn", "“Phấn” có vần ân và dấu sắc."),
            SpellingPuzzle("Bạn Hà chăm __ỉ luyện viết mỗi ngày.", listOf("ch", "tr"), "ch", "Trong “chăm chỉ”, tiếng “chỉ” bắt đầu bằng ch."),
            SpellingPuzzle("Lan mở trang đ__ của cuốn vở mới.", listOf("ầu", "ậu"), "ầu", "Trang thứ nhất là trang “đầu”, có vần âu."),
            SpellingPuzzle("Cô giao cho mỗi nh__ một bức tranh để cùng thảo luận.", listOf("óm", "ắm"), "óm", "Các bạn cùng làm việc tạo thành một “nhóm”."),
            SpellingPuzzle("Tổ em đo chiều dài bàn bằng thước d__.", listOf("ây", "ay"), "ây", "Loại thước mềm có thể cuộn lại là “thước dây”.")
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
            WordPuzzle("Việc dùng chổi làm sạch nền nhà.", listOf("quét", "nhà"), listOf("lau", "nhà", "quét")),
            WordPuzzle("Đồ dùng gồm một đôi que để gắp thức ăn.", listOf("đôi", "đũa"), listOf("đũa", "bát", "đôi")),
            WordPuzzle("Vật dùng để bưng nhiều món ăn ra bàn cùng một lúc.", listOf("cái", "khay"), listOf("khay", "thìa", "cái")),
            WordPuzzle("Việc khẽ hát cho em bé dễ ngủ.", listOf("hát", "ru"), listOf("ru", "đàn", "hát")),
            WordPuzzle("Vật treo trên tường để cả nhà xem giờ.", listOf("đồng", "hồ"), listOf("hồ", "giờ", "đồng")),
            WordPuzzle("Đồ làm bằng vải dùng để lau mặt.", listOf("khăn", "mặt"), listOf("áo", "mặt", "khăn")),
            WordPuzzle("Việc bày bát, đũa và thức ăn ra trước bữa ăn.", listOf("dọn", "cơm"), listOf("cơm", "nấu", "dọn"))
        ),
        listOf(
            WordCard("Sum họp", "Gặp gỡ và quây quần đông đủ.", "Tối cuối tuần, cả nhà sum họp bên bàn ăn."),
            WordCard("Chăm sóc", "Để ý và giúp ai đó khỏe mạnh hơn hoặc chăm cho cây, con vật lớn lên.", "Em chăm sóc chậu hoa bằng cách tưới nước mỗi sáng."),
            WordCard("Ân cần", "Quan tâm đến người khác qua từng việc nhỏ.", "Bố ân cần đắp chăn cho em."),
            WordCard("Quây quần", "Tụ lại gần nhau một cách thân mật.", "Chúng em quây quần bên bà nghe kể chuyện."),
            WordCard("Nhớ nhung", "Thường nghĩ đến người hoặc nơi mình yêu quý khi ở xa.", "Xa nhà, Lan nhớ nhung căn bếp của bà."),
            WordCard("Dịu dàng", "Nhẹ nhàng trong lời nói hoặc cử chỉ.", "Mẹ dịu dàng chải tóc cho em."),
            WordCard("Thăm hỏi", "Đến thăm hoặc hỏi tin để biết tình hình của ai đó.", "Cả nhà đến thăm hỏi ông khi ông bị ốm."),
            WordCard("Ngăn nắp", "Sắp xếp gọn gàng, đúng chỗ.", "Em xếp dép ngăn nắp bên cửa."),
            WordCard("Dỗ dành", "Dùng lời nói hoặc cử chỉ nhẹ nhàng để ai đó nguôi buồn.", "Chị dỗ dành em bé khi em bị ngã."),
            WordCard("Đầm ấm", "Có cảm giác vui và gần gũi vì mọi người thương yêu nhau.", "Bữa cơm ngày Tết thật đầm ấm."),
            WordCard("Thoăn thoắt", "Làm các động tác rất nhanh và khéo.", "Đôi tay bà thoăn thoắt đan khăn."),
            WordCard("Thơm phức", "Có mùi thơm rõ và dễ chịu.", "Nồi xôi mẹ vừa mở nắp thơm phức."),
            WordCard("Tỉ tê", "Nói với nhau nhỏ nhẹ, thân mật.", "Hai chị em tỉ tê kể chuyện trước giờ ngủ."),
            WordCard("Khéo tay", "Biết dùng đôi tay để làm đồ vật đẹp hoặc làm việc thật khéo.", "Chị em khéo tay, tự gấp được cả đàn hạc giấy."),
            WordCard("Tươm tất", "Gọn gàng và được chuẩn bị cẩn thận.", "Bố xếp chăn gối tươm tất trước khi đón khách."),
            WordCard("Bậu cửa", "Phần nằm ngang ở mép dưới cửa sổ.", "Mèo con nằm sưởi nắng trên bậu cửa.")
        ),
        listOf(
            SpellingPuzzle("Chị __ấp quần áo rồi cất vào tủ.", listOf("gh", "g"), "g", "“Gấp” có âm â nên dùng g."),
            SpellingPuzzle("Em __é phòng ông để chúc ông ngủ ngon.", listOf("g", "gh"), "gh", "“Ghé” có âm e nên dùng gh."),
            SpellingPuzzle("Em rót __ước mời bà.", listOf("l", "n"), "n", "Trong “nước uống”, tiếng “nước” bắt đầu bằng n."),
            SpellingPuzzle("Bố treo áo lên chiếc __óc.", listOf("m", "n"), "m", "Vật dùng để treo áo gọi là “móc”."),
            SpellingPuzzle("Bà ngồi trên __ế gỗ.", listOf("g", "gh"), "gh", "Trước ê trong “ghế”, em dùng gh."),
            SpellingPuzzle("Chị mở __ửa sổ cho thoáng.", listOf("c", "k"), "c", "Trong “cửa sổ”, tiếng “cửa” bắt đầu bằng c."),
            SpellingPuzzle("Mẹ đắp chiếc ch__ bông cho em bé.", listOf("ăn", "ân"), "ăn", "Đồ đắp khi ngủ là “chăn”, có vần ăn."),
            SpellingPuzzle("Bố đặt nồi canh lên b__ ăn.", listOf("àng", "àn"), "àn", "Cả nhà ngồi bên “bàn ăn”. Tiếng “bàn” kết thúc bằng n."),
            SpellingPuzzle("Chị rửa sạch chiếc __ảo vừa rán trứng.", listOf("tr", "ch"), "ch", "Đồ dùng để rán trứng là “chảo”."),
            SpellingPuzzle("Ông khép cánh cổng thật __ẹ để em bé ngủ.", listOf("nh", "ng"), "nh", "Làm khẽ, ít gây tiếng động là làm “nhẹ”."),
            SpellingPuzzle("Bà bỏ quả ch__ chín vào rổ.", listOf("uối", "uội"), "uối", "“Chuối” có vần uôi và dấu sắc."),
            SpellingPuzzle("Bố dùng chiếc __éo để cắt vải.", listOf("c", "k"), "k", "Dụng cụ có hai lưỡi để cắt vải là “kéo”.")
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
            WordPuzzle("Nơi có nhiều cây, ghế ngồi và lối đi để mọi người dạo chơi.", listOf("công", "viên"), listOf("chợ", "viên", "công")),
            WordPuzzle("Người điều khiển xe buýt đưa khách đến các bến.", listOf("tài", "xế"), listOf("xế", "vé", "tài")),
            WordPuzzle("Nơi hành khách chờ tàu hỏa.", listOf("nhà", "ga"), listOf("ga", "sân", "nhà")),
            WordPuzzle("Nơi có bác sĩ, y tá chăm sóc người trong xã.", listOf("trạm", "y", "tế"), listOf("tế", "trạm", "xe", "y")),
            WordPuzzle("Người đưa thư đến từng nhà.", listOf("bưu", "tá"), listOf("thư", "tá", "bưu")),
            WordPuzzle("Nơi mọi người trong khu phố đến đọc sách, tập múa và sinh hoạt chung.", listOf("nhà", "văn", "hóa"), listOf("hóa", "nhà", "sân", "văn")),
            WordPuzzle("Ngọn đèn trên tháp cao ven bờ giúp tàu thuyền tìm hướng.", listOf("đèn", "biển"), listOf("biển", "đèn", "sóng"))
        ),
        listOf(
            WordCard("Chung tay", "Góp sức cùng nhau làm một việc.", "Các bạn chung tay gom rác sau buổi sinh hoạt."),
            WordCard("Nhường nhịn", "Sẵn lòng nhường điều gì đó cho người khác để hòa thuận.", "Hai em nhường nhịn nhau khi cùng chơi bộ xếp hình."),
            WordCard("Tình nguyện", "Tự mình nhận làm việc có ích cho người khác.", "Anh em tình nguyện trồng cây ở sân chung."),
            WordCard("Góp sức", "Thêm công sức của mình vào việc chung.", "Từng gia đình góp sức sửa lại sân chơi."),
            WordCard("Thân thiện", "Gần gũi và dễ làm quen.", "Bác hàng xóm chào em bằng nụ cười thân thiện."),
            WordCard("Giúp đỡ", "Làm điều gì đó để người khác bớt khó khăn.", "Các bạn giúp đỡ nhau khi dọn lớp."),
            WordCard("Kiên nhẫn", "Bình tĩnh chờ hoặc tiếp tục làm dù mất thời gian.", "Em kiên nhẫn chờ tới lượt lấy nước."),
            WordCard("Chia sẻ", "Cho người khác cùng dùng hoặc cùng biết điều gì.", "Mai chia sẻ hộp bút màu với bạn."),
            WordCard("Quyên góp", "Gom tiền hoặc đồ dùng của nhiều người để giúp một việc chung.", "Lớp em quyên góp sách cho các bạn vùng xa."),
            WordCard("Dẫn đường", "Chỉ lối hoặc đi trước để người khác đi theo.", "Chị dẫn đường cho bác đến trạm xe buýt."),
            WordCard("Công cộng", "Dành cho nhiều người cùng sử dụng.", "Công viên là nơi công cộng."),
            WordCard("Tái chế", "Dùng vật liệu đã qua sử dụng để làm ra sản phẩm mới.", "Giấy cũ có thể được tái chế thành giấy mới."),
            WordCard("Đoàn kết", "Gắn bó và cùng góp sức vì việc chung.", "Các bạn đoàn kết kéo dây trong hội thi."),
            WordCard("Tiếp sức", "Góp thêm sức để người khác tiếp tục làm việc gì đó.", "Thấy bác kéo xe lên dốc, anh chạy tới tiếp sức."),
            WordCard("Giao lộ", "Nơi các con đường gặp nhau.", "Ở giao lộ, mọi người dừng lại khi đèn đỏ."),
            WordCard("Phiên chợ", "Buổi họp chợ diễn ra theo một lịch nhất định.", "Em theo bà đi phiên chợ sáng chủ nhật.")
        ),
        listOf(
            SpellingPuzzle("Bác hàng xóm __úp em dắt xe qua đoạn đường dốc.", listOf("d", "gi", "r"), "gi", "Tiếng “giúp” viết với gi."),
            SpellingPuzzle("Em bỏ __ác vào thùng bên lối đi.", listOf("gi", "r", "d"), "r", "Tiếng “rác” viết với r."),
            SpellingPuzzle("Mọi người cùng __ồng cây ven đường.", listOf("tr", "ch"), "tr", "Khi đặt cây xuống đất để cây lớn lên, em viết “trồng”."),
            SpellingPuzzle("Em nhặt tờ __ấy bỏ vào thùng.", listOf("d", "gi"), "gi", "Vật liệu dùng để viết gọi là “giấy”."),
            SpellingPuzzle("Các bạn giúp bác __ẩy xe.", listOf("đ", "d"), "đ", "Dùng sức làm xe tiến tới là “đẩy xe”."),
            SpellingPuzzle("Trẻ em vui chơi trong __ân chung.", listOf("x", "s"), "s", "Khoảng đất trống để vui chơi gọi là “sân”."),
            SpellingPuzzle("Xe buýt dừng ở b__ để đón khách.", listOf("ến", "ên"), "ến", "Nơi xe dừng đón khách là “bến”, có dấu sắc."),
            SpellingPuzzle("Các bạn đi bộ qua đường trên __ạch kẻ trắng.", listOf("d", "v"), "v", "Đường kẻ trên mặt đường gọi là “vạch”."),
            SpellingPuzzle("Bác công nhân dùng __ổi tre quét lá.", listOf("tr", "ch"), "ch", "Dụng cụ để quét lá là “chổi”."),
            SpellingPuzzle("Em đến bưu cục mua t__ để dán lên phong bì.", listOf("em", "êm"), "em", "Miếng giấy nhỏ dán lên phong bì là “tem”."),
            SpellingPuzzle("Chiếc xe cứu h__ chở lính đến dập lửa.", listOf("ỏa", "ỏi"), "ỏa", "Xe dùng để chữa cháy được gọi là “xe cứu hỏa”."),
            SpellingPuzzle("Người đi xe đạp dừng lại khi đèn giao th__ báo đỏ.", listOf("ông", "ong"), "ông", "Trong “giao thông”, tiếng “thông” có vần ông.")
        )
    )
)
