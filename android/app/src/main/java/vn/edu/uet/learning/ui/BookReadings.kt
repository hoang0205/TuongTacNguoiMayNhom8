package vn.edu.uet.learning.ui

import androidx.annotation.DrawableRes
import vn.edu.uet.learning.R

internal data class BookReading(
    val number: Int,
    val title: String,
    val author: String,
    val pages: String,
    @DrawableRes val image: Int,
    val imageDescription: String,
    val warmUp: String,
    val passage: String,
    val question: String,
    val answers: List<String>,
    val correct: Int,
    val hint: String,
    val languageTask: String,
    val writingTask: String,
    val example: String,
    val applyTask: String
)

// Văn bản và tranh: Tiếng Việt 3, tập một, Kết nối tri thức với cuộc sống.
internal val bookReadings = listOf(
    BookReading(
        number = 1, title = "Ngày gặp lại", author = "Minh Dương", pages = "10–11",
        image = R.drawable.book_scene_01, imageDescription = "Chi và Sơn ngồi bên thềm với chiếc diều.",
        warmUp = "Em muốn kể gì với bạn sau một kì nghỉ dài?",
        passage = """
            Chi mở tung cửa sổ đón những tia nắng đầu thu. Thế là hết hè rồi. Ngày mai bắt đầu năm học mới.

            Có tiếng gọi ngoài cổng. Chi nhìn ra, thấy Sơn giơ chiếc diều rất xinh, vẫy rối rít:
            – Cho cậu này.

            Chi mừng rỡ chạy ra. Sơn về quê từ đầu hè, giờ gặp lại, hai bạn có bao nhiêu chuyện. Sơn kể ở quê, cậu được theo ông bà đi trồng rau, câu cá. Chiều chiều, cậu thường cùng bạn thả diều. Khi diều lên cao, cậu nằm lăn ra bãi cỏ ngắm trời. Cánh diều đứng im như ngủ thiếp đi trên bầu trời xanh.

            Nhìn Sơn đen nhẻm, mắt lấp lánh khi kể chuyện, Chi chợt thấy buồn:
            – Tớ chẳng được đi đâu.
            – Nhưng mẹ tớ bảo cậu biết đi xe đạp rồi.
            – Ừ, tớ ở nhà tập xe thôi.
            – Thế cậu được đạp xe đi khắp nơi mà.

            Chi cười:
            – Ừ nhỉ.

            Thế là Chi kể bố dạy Chi đi xe đạp. Bây giờ, Chi đã đạp xe bon bon. Con đường quen thuộc bỗng trở nên mới mẻ.

            Cứ như vậy, hai bạn thi nhau kể những trải nghiệm mùa hè.
            Ngày mai đi học rồi, nhưng mùa hè chắc sẽ theo các bạn vào lớp học.
        """.trimIndent(),
        question = "Trong hè, Chi học được điều gì?", answers = listOf("Thả diều", "Đi xe đạp", "Câu cá"), correct = 1,
        hint = "Tìm đoạn Chi kể về việc bố đã dạy mình.",
        languageTask = "Tìm hai từ tả vẻ vui mừng của hai bạn.",
        writingTask = "Viết hai câu về một việc em mới học.",
        example = "Hè này, em đã biết đi xe đạp.",
        applyTask = "Kể chuyện mùa hè cho một người bạn."
    ),
    BookReading(
        number = 2, title = "Về thăm quê", author = "Xuân Hoài · Trích", pages = "13",
        image = R.drawable.book_scene_02, imageDescription = "Bà và cháu đứng dưới những cây trái trong vườn.",
        warmUp = "Em thích làm gì khi về thăm người thân?",
        passage = """
            Nghỉ hè em thích nhất
            Được theo mẹ về quê
            Bà em cũng mừng ghê
            Khi thấy em vào ngõ.

            Mảnh vườn quê bé nhỏ
            Bao nhiêu là thứ cây
            Bà mỗi năm mỗi gầy
            Chắc bà luôn vất vả.

            Vườn bà có nhiều quả
            Cháu chẳng mấy lúc ăn
            Bà bảo thích để dành
            Cho cháu về ra hái.

            Em mồ hôi nhễ nhại
            Bà theo quạt liền tay
            Từ tay bà gió đến
            Thơm bao hương vườn đầy

            Thoáng nghe bà kể chuyện
            Gió thơm say chập chờn.
        """.trimIndent(),
        question = "Bà để dành quả trong vườn cho ai?", answers = listOf("Cho mẹ", "Cho hàng xóm", "Cho cháu"), correct = 2,
        hint = "Đọc lại khổ thơ bắt đầu bằng “Vườn bà có nhiều quả”.",
        languageTask = "Tìm từ chỉ hoạt động của bà khi cháu nóng.",
        writingTask = "Viết hai câu kể một việc người thân làm cho em.",
        example = "Bà quạt cho em khi trời nóng.",
        applyTask = "Nói lời cảm ơn với người đã chăm sóc em."
    ),
    BookReading(
        number = 3, title = "Cánh rừng trong nắng", author = "Vũ Hùng", pages = "17–18",
        image = R.drawable.book_scene_03, imageDescription = "Ông và các bạn nhỏ đi giữa cánh rừng có nắng xuyên qua kẽ lá.",
        warmUp = "Nhìn tranh, em muốn lắng nghe âm thanh nào?",
        passage = """
            Làng tôi ở lưng Trường Sơn, giữa vùng núi non trùng điệp. Một hôm, tôi và mấy đứa bạn được ông tôi cho đi thăm rừng. Đứa nào cũng vui.

            Hôm đó là một ngày nắng ráo. Ông đưa cho mỗi đứa một tàu lá cọ che nắng. Chưa hết mùa mưa, đâu đâu cũng thấy cây ra thêm chồi và cỏ mọc xanh um. Đi trong rừng, nghe rất rõ tiếng suối róc rách và tiếng chim hót líu lo.

            Mặt trời chiếu những luồng sáng qua kẽ lá. Cây cối vươn ngọn lên cao tít đón nắng. Nhiều cây thân thẳng tắp, tán lá tròn xoe. Những con sóc nâu cong đuôi nhảy thoăn thoắt qua các cành cây. Thấy có người đi tới, chúng dừng cả lại, nhìn ngơ ngác.

            Khi nắng đã nhạt màu trên những vòm cây, chúng tôi ra về trong tiếc nuối. Trên đường, ông kể về những cánh rừng thuở xưa. Biết bao cảnh sắc như hiện ra trước mắt chúng tôi: bầy vượn tinh nghịch đánh đu trên cành cao, đàn hươu nai xinh đẹp và hiền lành rủ nhau ra suối, những vạt cỏ đẫm sương long lanh trong nắng.
        """.trimIndent(),
        question = "Ông đưa cho mỗi bạn nhỏ vật gì để che nắng?", answers = listOf("Một tàu lá cọ", "Một chiếc ô", "Một chiếc mũ"), correct = 0,
        hint = "Tìm việc ông làm lúc bắt đầu chuyến đi.",
        languageTask = "Ghép “róc rách” và “líu lo” với âm thanh phù hợp.",
        writingTask = "Viết hai câu tả âm thanh em nghe ngoài trời.",
        example = "Em nghe tiếng chim líu lo trên cành.",
        applyTask = "Nhắm mắt lắng nghe và gọi tên một âm thanh quanh em."
    ),
    BookReading(
        number = 4, title = "Lần đầu ra biển", author = "Theo Nguyễn Văn Chương", pages = "21–22",
        image = R.drawable.book_scene_04, imageDescription = "Thắng và Hải ngồi trên bãi cát nhìn một con còng nhỏ.",
        warmUp = "Nếu lần đầu ra biển, em muốn nhìn thấy điều gì?",
        passage = """
            – A! Biển! Biển đây rồi. Thích quá!

            Thắng reo toáng lên, vượt qua bố và anh Thái chạy ào ra bãi cát. Từ thuở bé đến giờ, Thắng đã được thấy biển bao giờ đâu. Cậu đứng ngây ra nhìn biển. Ôi! Biển rộng quá, xanh quá, chẳng nhìn thấy bờ bên kia đâu.

            Thắng đi xuống gần mép nước. Ồ! Có con gì bé tẹo đang chạy trên cát. Thắng rón rén đến gần, nhưng vụt một cái, nó biến ngay vào hang.

            – Cậu có biết con gì đấy không?

            Thắng giật mình ngẩng lên nhìn, thấy một bạn trai đang đứng cười. Thắng cũng cười làm quen:
            – Con gì mà chạy nhanh thế nhỉ?
            – Con còng gió, cậu không biết sao?
            – Không, bây giờ tớ mới được ra biển. Thế tên cậu là gì?
            – Tớ là Hải. Còn tên cậu?
            – Tớ là Thắng. Nhà tớ ở Hà Nội. Nghỉ hè, tớ được bố cho vào Quy Nhơn thăm bác tớ.
            – Ở Hà Nội không có biển à?

            Thắng cười:
            – Hà Nội chỉ có Hồ Gươm, Hồ Tây, sông Hồng thôi. Hồ Tây rộng lắm nhưng không rộng bằng biển thế này.

            Hải dẫn Thắng đi dọc bờ biển, chỉ cho bạn Mũi Én, Ghềnh Ráng,...
            Lúc tạm biệt, hai đứa hẹn chiều mai lại gặp nhau.
        """.trimIndent(),
        question = "Con gì chạy nhanh rồi biến vào hang trên bãi cát?", answers = listOf("Con cá", "Con còng gió", "Con ốc"), correct = 1,
        hint = "Hải gọi tên con vật khi trò chuyện với Thắng.",
        languageTask = "Tìm hai từ Thắng dùng để tả biển.",
        writingTask = "Viết lời chào để làm quen với một bạn mới.",
        example = "Chào cậu, tớ là An. Cậu tên là gì?",
        applyTask = "Cùng người thân đóng vai Thắng và Hải."
    ),
    BookReading(
        number = 5, title = "Nhật kí tập bơi", author = "Nguyễn Ngọc Mai Chi", pages = "26–27",
        image = R.drawable.book_scene_05, imageDescription = "Cô giáo đỡ bạn nhỏ tập nổi trong bể bơi.",
        warmUp = "Có việc gì lúc mới tập em thấy khó không?",
        passage = """
            Ngày… tháng…
            Hôm nay, mẹ đưa mình đi tập bơi. Mình rất phấn khích vì được mẹ chuẩn bị cho một chiếc mũ bơi cùng cặp kính bơi màu hồng rất đẹp. Cô giáo cũng khen đồ bơi của mình đáng yêu.

            Đầu tiên, cô dạy mình tập thở. Nhưng khi thở dưới nước, mình toàn bị sặc. Mình sợ đến mức không dám xuống nước nữa. Mẹ bảo do mình chưa quen. Mẹ vỗ về, động viên mình mãi. Thế là mình tiếp tục tập luyện.

            Cuối buổi, mình vẫn chưa thở dưới nước được. Mình thấy hơi buồn. Mình nghĩ lần sau, mình sẽ tập tốt hơn.

            Ngày… tháng…
            Hôm nay, mình đã có cảm giác thích đi bơi. Mình không còn bị sặc nữa. Mình đã quen thở dưới nước rồi.

            Cô dạy mình động tác bơi ếch. Động tác đó thật lạ! Khi đạp chân, mình giống hệt như một con ếch ộp.

            Ngày… tháng…
            Học bơi chẳng dễ một chút nào. Thế mà mình đã biết bơi rồi. Mình như chú cá nhỏ tung tăng trong nước. Kể cũng lạ, hôm trước mình giống ếch, hôm nay mình lại giống cá. Chẳng sao, con nào cũng biết bơi mà. Giống như mình ấy.
        """.trimIndent(),
        question = "Ở buổi đầu tiên, cô dạy bạn nhỏ tập gì?", answers = listOf("Đạp chân", "Bơi nhanh", "Tập thở"), correct = 2,
        hint = "Đọc câu bắt đầu bằng “Đầu tiên”.",
        languageTask = "Tìm từ chỉ cảm xúc của bạn ở buổi tập đầu.",
        writingTask = "Viết hai câu nhật kí về lần em tập một việc mới.",
        example = "Hôm nay, mình tập buộc dây giày.",
        applyTask = "Kể cho người thân nghe điều giúp em kiên trì."
    ),
    BookReading(
        number = 6, title = "Tập nấu ăn", author = "Trung Sơn", pages = "30–31",
        image = R.drawable.book_scene_06, imageDescription = "Hai mẹ con chuẩn bị rau, trứng và thịt trong bếp.",
        warmUp = "Em nhận ra những nguyên liệu nào trong tranh?",
        passage = """
            Hôm nay, mình vào bếp cùng mẹ và học được công thức làm món trứng đúc thịt. Món này dễ làm mà lại ngon. Mình chia sẻ với các bạn. Các bạn thử tham khảo nhé!

            Cách làm trứng đúc thịt

            Nguyên liệu
            • Trứng gà: 3 quả
            • Thịt nạc vai: 1 lạng
            • Dầu ăn, nước mắm, muối, hành khô

            Các bước thực hiện
            1. Rửa sạch thịt, băm nhỏ hoặc xay nhuyễn.

            2. Đập trứng vào bát, cho thêm thịt xay, hành khô băm nhỏ, một chút muối, một chút nước mắm, đánh đều.

            3. Cho dầu ăn vào chảo, đun nóng.

            4. Cho hỗn hợp trứng và thịt vào dàn đều khắp chảo, rán vàng mặt dưới (từ 5 – 7 phút) với lửa nhỏ. Lật mặt còn lại, rán vàng.

            5. Bày ra đĩa.
        """.trimIndent(),
        question = "Theo công thức, cần chuẩn bị mấy quả trứng?", answers = listOf("Ba quả", "Hai quả", "Bốn quả"), correct = 0,
        hint = "Tìm dòng “Trứng gà” ở mục Nguyên liệu.",
        languageTask = "Tìm ba từ chỉ hoạt động trong công thức.",
        writingTask = "Viết hai câu kể một việc em giúp người lớn trong bếp.",
        example = "Em xếp bát lên bàn trước bữa cơm.",
        applyTask = "Cùng người lớn đọc tên nguyên liệu của một món em thích."
    ),
    BookReading(
        number = 7, title = "Mùa hè lấp lánh", author = "Nguyễn Quỳnh Mai", pages = "34",
        image = R.drawable.book_scene_07, imageDescription = "Hai bạn nhỏ ăn kem trên ghế giữa vườn hoa mùa hè.",
        warmUp = "Điều gì khiến em thích một ngày hè?",
        passage = """
            Sớm nay em thức dậy
            Trời sáng tự bao giờ
            Mùa hè kì lạ chưa
            Mặt trời ưa dậy sớm.

            Nắng cho cây chóng lớn
            Cho hoa lá thêm màu
            Cho mình chơi thật lâu
            Ngày hè dài bất tận.

            Buổi chiều trôi thật chậm
            Mặt trời mải rong chơi
            Đủng đỉnh mãi chân trời
            Mà vẫn chưa lặn xuống.

            Mùa hè thật sung sướng
            Có nắng lại có kem
            Có những cơn gió êm
            Và ngày dài lấp lánh.
        """.trimIndent(),
        question = "Nắng giúp cây thế nào trong bài thơ?", answers = listOf("Ngủ lâu", "Chóng lớn", "Rụng lá"), correct = 1,
        hint = "Tìm câu thơ mở đầu khổ thứ hai.",
        languageTask = "Tìm từ trong bài có nghĩa là thong thả, chậm rãi.",
        writingTask = "Viết hai câu tả buổi sáng mùa hè của em.",
        example = "Nắng sớm rọi qua cửa sổ phòng em.",
        applyTask = "Nhìn một cây dưới nắng và kể màu sắc em thấy."
    ),
    BookReading(
        number = 8, title = "Tạm biệt mùa hè", author = "Theo Vũ Thị Huyền Trang", pages = "38–39",
        image = R.drawable.book_scene_08, imageDescription = "Diệu cùng mẹ hái chôm chôm chín trong vườn.",
        warmUp = "Em nhớ nhất điều gì khi mùa hè kết thúc?",
        passage = """
            Đêm nay, Diệu nằm mãi mà không ngủ được vì háo hức chờ sớm mai đến lớp. Sau kì nghỉ hè, bạn bè gặp nhau sẽ có bao nhiêu chuyện vui để kể. Các bạn chắc sẽ kể về những chuyến du lịch kì thú của mình: ra biển, lên núi, đến thăm những thành phố lớn,... Còn Diệu, Diệu sẽ kể với các bạn những gì nhỉ?

            Mùa hè của Diệu đơn giản lắm. Chiều nào Diệu cũng theo mẹ đi các vườn thu hái quả. Hết chôm chôm lại đến bơ, sầu riêng,... Được đến nhiều mảnh vườn với vô vàn cây trái khác nhau thật là thích!

            Mùa hè của Diệu là những lần đến chơi nhà bà cụ Khởi ở cuối làng. Bà bị mù nhưng vẫn có thể làm hết mọi việc trong nhà. Bà đi không cần gậy dò đường. Diệu thường tỉ tê trò chuyện với bà. Bà là cả một kho chuyện thú vị.

            Mùa hè của Diệu là những buổi ra chợ cùng mẹ. Khu chợ quê nghèo ấy thật giản dị mà gần gũi, thân quen. Diệu yêu những người cô, người bác tảo tần bán từng giỏ cua, mớ tép; yêu cả những người bà sáng nào cũng dắt cháu đi mua một ít kẹo bột, vài chiếc bánh mì,...

            Tạm biệt mùa hè, mai Diệu sẽ bước vào năm học mới...
        """.trimIndent(),
        question = "Chiều hè, Diệu thường theo mẹ đi đâu?", answers = listOf("Đi ra biển", "Đi leo núi", "Đi thu hái quả"), correct = 2,
        hint = "Đọc đoạn bắt đầu bằng “Mùa hè của Diệu đơn giản lắm”.",
        languageTask = "Kể tên ba loại quả xuất hiện trong bài.",
        writingTask = "Viết hai câu về một nơi thân quen trong hè.",
        example = "Em thích theo mẹ ra khu chợ gần nhà.",
        applyTask = "Hỏi người thân về một kỉ niệm mùa hè của họ."
    ),
    BookReading(
        number = 9, title = "Đi học vui sao", author = "Phạm Anh Xuân", pages = "43–44",
        image = R.drawable.book_scene_09, imageDescription = "Hai bạn nhỏ vui bước trên đường quê bên cánh đồng.",
        warmUp = "Điều gì ở trường khiến em thấy vui?",
        passage = """
            Sáng nay em đi học
            Bình minh nắng xôn xao
            Trong lành làn gió mát
            Mơn man đôi má đào.

            Lật từng trang sách mới
            Chao ôi là thơm tho
            Này đây là nương lúa
            Dập dờn những cánh cò.

            Bao nhiêu chuyện cổ tích
            Cũng có trong sách hay
            Cô dạy múa, dạy hát
            Làm đồ chơi khéo tay.

            Giờ ra chơi cùng bạn
            Em náo nức nô đùa
            Khi mệt lại túm tụm
            Cùng vẽ tranh say sưa.

            Tan học em ùa chạy
            Đồng quê lúa chín vàng
            Nhịp chân theo nhịp hát
            Lòng em vui xốn xang.
        """.trimIndent(),
        question = "Khi chơi mệt, các bạn túm tụm làm gì?", answers = listOf("Vẽ tranh", "Đọc nhật kí", "Tưới cây"), correct = 0,
        hint = "Đọc khổ thơ nói về giờ ra chơi.",
        languageTask = "Tìm hai từ diễn tả niềm vui của bạn nhỏ.",
        writingTask = "Viết hai câu về giờ ra chơi em thích nhất.",
        example = "Em và các bạn cùng vẽ một bức tranh.",
        applyTask = "Kể cho người thân nghe một chuyện vui ở lớp."
    ),
    BookReading(
        number = 10, title = "Con đường đến trường", author = "Đỗ Đăng Dương", pages = "46–47",
        image = R.drawable.book_scene_10, imageDescription = "Các bạn nhỏ đi trên con đường quanh sườn đồi.",
        warmUp = "Trên đường tới trường, em thường nhìn thấy gì?",
        passage = """
            Con đường đưa tôi đến trường nằm vắt vẻo lưng chừng đồi. Mặt đường mấp mô. Hai bên đường lúp xúp những bụi cây cỏ dại, cây lạc tiên. Cây lạc tiên ra quả quanh năm. Vì thế, con đường luôn phảng phất mùi lạc tiên chín. Bọn con gái lớp tôi hay tranh thủ hái vài quả để vừa đi vừa nhấm nháp.

            Có đoạn, con đường như buông mình xuống chân đồi. Ngày nắng, tôi và lũ bạn thường thi xem ai chạy nhanh hơn. Gió vù vù bên tai. Đất dưới chân xốp nhẹ như bông, thỉnh thoảng một viên đá dăm hoặc một viên sỏi nhói nhẹ vào gan bàn chân.

            Vào mùa mưa, con đường lầy lội và trơn trượt. Để khỏi ngã, tôi thường tháo phăng đôi dép nhựa và bước đi bằng cách bấm mười đầu ngón chân xuống mặt đường. Đôi khi chúng tôi phải đi cắt qua cánh rừng vầu, rừng nứa vì nhiều khúc đường ngập trong nước lũ.

            Cô giáo tôi là người vùng xuôi. Bàn chân cô lẫn vào bàn chân học trò trên con đường đến trường. Ấy là do nhiều hôm mưa rét, cô thường đứng đợi chúng tôi ở những đoạn đường khó đi để đưa chúng tôi đến lớp. Vì thế, tôi chẳng nghỉ buổi học nào.
        """.trimIndent(),
        question = "Những hôm mưa rét, cô giáo đợi học trò ở đâu?", answers = listOf("Ở sân trường", "Ở đoạn đường khó đi", "Ở chợ"), correct = 1,
        hint = "Đọc đoạn cuối và tìm chỗ cô giáo đứng đợi.",
        languageTask = "Tìm hai từ tả mặt đường khi trời mưa.",
        writingTask = "Viết hai câu tả con đường em thường đi.",
        example = "Con đường đến trường của em có một hàng cây.",
        applyTask = "Chỉ cho người thân một nơi em nhớ trên đường đi học."
    )
)
