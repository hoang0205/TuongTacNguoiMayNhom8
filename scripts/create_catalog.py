"""Rebuild the practice catalog of original stories and attributed textbook poetry."""
import json
from pathlib import Path

# title, content, question/choices/correct index. Each skill/level has 2 texts and 5 questions.
groups = {
    ('DETAIL', 'BASIC'): [
        ('Chiếc ô của Lan', 'Sáng nay trời mưa. Lan mang chiếc ô màu vàng đến trường. Trước cổng trường, Lan gặp bạn Nam. Hai bạn cùng đi vào lớp.', [
            ('Chiếc ô của Lan có màu gì?', ['Vàng', 'Đỏ', 'Xanh'], 0, 'Trong bài, Lan mang chiếc ô màu vàng.'),
            ('Lan gặp ai trước cổng trường?', ['Bà', 'Nam', 'Mai'], 1, 'Lan gặp bạn Nam trước cổng trường.'),
            ('Thời tiết sáng nay thế nào?', ['Có tuyết', 'Nắng', 'Mưa'], 2, 'Câu đầu cho biết sáng nay trời mưa.')]),
        ('Vườn rau của ông', 'Chiều thứ bảy, Bình giúp ông tưới rau trong vườn. Ông trồng rau cải và cà chua. Bình dùng chiếc bình nhỏ để tưới nước.', [
            ('Bình giúp ông làm gì?', ['Tưới rau', 'Sơn cửa', 'Đọc sách'], 0, 'Bình giúp ông tưới rau trong vườn.'),
            ('Ông trồng những cây gì?', ['Hoa hồng và hoa cúc', 'Rau cải và cà chua', 'Cam và xoài'], 1, 'Bài viết nêu rau cải và cà chua.')]),
    ],
    ('DETAIL', 'EXTENDED'): [
        ('Góc đọc sách', 'Thư viện mở cửa lúc tám giờ sáng. Mai chọn một cuốn sách về các loài chim rồi ngồi cạnh cửa sổ. Trước khi ra về, Mai đặt sách lên xe trả sách, không để lại trên bàn.', [
            ('Thư viện mở cửa lúc mấy giờ?', ['Bảy giờ', 'Tám giờ', 'Chín giờ'], 1, 'Thư viện mở cửa lúc tám giờ sáng.'),
            ('Mai đọc sách về chủ đề nào?', ['Các loài chim', 'Tàu biển', 'Nấu ăn'], 0, 'Mai chọn sách về các loài chim.'),
            ('Mai đặt sách ở đâu trước khi về?', ['Trên bàn', 'Cạnh cửa sổ', 'Trên xe trả sách'], 2, 'Mai đặt sách lên xe trả sách.')]),
        ('Buổi quan sát cây', 'Lớp của An quan sát cây đậu vào sáng thứ hai. An đo cây cao mười xăng-ti-mét và thấy ba chiếc lá. Bạn ghi kết quả vào sổ màu xanh để tuần sau so sánh.', [
            ('An thấy cây đậu có mấy lá?', ['Hai', 'Ba', 'Bốn'], 1, 'An thấy ba chiếc lá.'),
            ('An ghi kết quả để làm gì?', ['Tuần sau so sánh', 'Đổi lấy đồ chơi', 'Gửi thư'], 0, 'Kết quả được ghi để tuần sau so sánh.')]),
    ],
    ('SEQUENCE', 'BASIC'): [
        ('Chuẩn bị đi học', 'Sáng dậy, Hà đánh răng. Sau đó, Hà ăn sáng. Cuối cùng, Hà đeo cặp đến trường.', [
            ('Hà làm gì đầu tiên?', ['Ăn sáng', 'Đánh răng', 'Đeo cặp'], 1, 'Hà đánh răng đầu tiên.'),
            ('Sau khi đánh răng, Hà làm gì?', ['Ăn sáng', 'Đi ngủ', 'Đọc truyện'], 0, 'Sau đó, Hà ăn sáng.'),
            ('Việc cuối cùng trong bài là gì?', ['Đánh răng', 'Ăn sáng', 'Đeo cặp đến trường'], 2, 'Cuối cùng, Hà đeo cặp đến trường.')]),
        ('Trồng một hạt đậu', 'Đầu tiên, Minh cho đất vào cốc. Tiếp theo, Minh đặt hạt đậu vào đất. Sau cùng, Minh tưới một ít nước.', [
            ('Trước khi đặt hạt đậu, Minh làm gì?', ['Cho đất vào cốc', 'Tưới nước', 'Cất cốc'], 0, 'Minh cho đất vào cốc trước khi đặt hạt.'),
            ('Minh tưới nước khi nào?', ['Trước khi cho đất', 'Sau khi đặt hạt', 'Trước khi lấy cốc'], 1, 'Tưới nước là bước sau cùng.')]),
    ],
    ('SEQUENCE', 'EXTENDED'): [
        ('Làm thiệp tặng bà', 'Trước hết, Vy gấp đôi tờ giấy. Bạn vẽ một bông hoa ở mặt ngoài rồi viết lời chúc bên trong. Đợi mực khô, Vy mới cho tấm thiệp vào phong bì.', [
            ('Vy làm gì trước khi vẽ hoa?', ['Gấp giấy', 'Cho thiệp vào phong bì', 'Viết lời chúc'], 0, 'Vy gấp đôi tờ giấy trước hết.'),
            ('Sau khi vẽ hoa, Vy làm gì?', ['Đợi bà đến', 'Viết lời chúc', 'Bỏ giấy đi'], 1, 'Bạn vẽ hoa rồi viết lời chúc bên trong.'),
            ('Khi nào Vy cho thiệp vào phong bì?', ['Khi chưa viết', 'Trước khi vẽ', 'Sau khi mực khô'], 2, 'Vy đợi mực khô rồi mới cho thiệp vào phong bì.')]),
        ('Mượn sách ở thư viện', 'Đức tìm tên cuốn sách trong danh mục rồi đến giá sách. Sau khi chọn được sách, Đức mang tới quầy để cô thủ thư ghi nhận. Xong bước đó, Đức mới mang sách về nhà.', [
            ('Đức làm gì ngay sau khi tìm tên sách?', ['Đến giá sách', 'Về nhà', 'Trả sách'], 0, 'Đức tìm tên sách rồi đến giá sách.'),
            ('Trước khi mang sách về, Đức cần làm gì?', ['Tự viết thêm vào sách', 'Nhờ thủ thư ghi nhận', 'Giấu sách trong cặp'], 1, 'Đức mang sách tới quầy để thủ thư ghi nhận trước khi về.')]),
    ],
    ('MAIN_IDEA', 'BASIC'): [
        ('Giữ lớp sạch', 'Sau giờ thủ công, các bạn nhặt giấy vụn. Lan lau bàn, còn Nam xếp lại ghế. Chẳng mấy chốc, lớp học đã gọn gàng.', [
            ('Bài kể chủ yếu về việc gì?', ['Các bạn dọn lớp', 'Các bạn đi bơi', 'Các bạn mua sách'], 0, 'Các hành động đều giúp lớp sạch và gọn.'),
            ('Tên nào phù hợp với bài?', ['Một ngày ở biển', 'Cùng dọn lớp', 'Chiếc bánh ngon'], 1, 'Cùng dọn lớp thể hiện nội dung chính.'),
            ('Các việc làm của Lan và Nam cùng giúp điều gì?', ['Lớp gọn gàng', 'Cây lớn nhanh', 'Trời hết mưa'], 0, 'Lau bàn và xếp ghế giúp lớp gọn gàng.')]),
        ('Chăm sóc chú mèo', 'Mỗi ngày, Hoa cho mèo ăn và thay nước sạch. Hoa còn chải lông nhẹ nhàng cho mèo. Hoa luôn nhớ đóng cổng để mèo không chạy ra đường.', [
            ('Bài chủ yếu nói về điều gì?', ['Học vẽ', 'Chăm sóc mèo', 'Chơi bóng'], 1, 'Các việc của Hoa đều nhằm chăm sóc và bảo vệ mèo.'),
            ('Câu nào tóm tắt đúng bài?', ['Hoa chăm sóc mèo hằng ngày', 'Hoa tìm một quả bóng', 'Hoa trồng cây mới'], 0, 'Bài mô tả việc Hoa chăm sóc mèo mỗi ngày.')]),
    ],
    ('MAIN_IDEA', 'EXTENDED'): [
        ('Mang theo bình nước', 'Lớp 3A rủ nhau mang bình nước cá nhân. Giờ ra chơi, các bạn lấy nước uống thay vì mua chai nhựa mới. Cuối tuần, cả lớp nhận ra thùng rác có ít chai nhựa hơn trước.', [
            ('Ý chính của bài là gì?', ['Bình nước có nhiều màu', 'Mang bình cá nhân giúp giảm chai nhựa bỏ đi', 'Giờ ra chơi kéo dài'], 1, 'Thói quen mang bình giúp giảm số chai nhựa trong rác.'),
            ('Chi tiết ít chai nhựa hơn cho thấy điều gì?', ['Thói quen mới có ích', 'Các bạn không uống nước', 'Thùng rác bị mất'], 0, 'Ít chai nhựa hơn là kết quả có ích của thói quen mới.'),
            ('Tên nào thể hiện rõ nội dung chính?', ['Sân trường ngày mưa', 'Một chiếc bàn mới', 'Bình nước nhỏ, thay đổi tốt'], 2, 'Tên này nêu vật dụng và thay đổi tích cực trong bài.')]),
        ('Cùng nhau qua cầu', 'Sau trận mưa, lối đi vào vườn bị đọng nước. Bố đặt một tấm ván chắc làm cầu. Chị giữ tay em nhỏ, còn anh nhắc mọi người đi chậm. Cả nhà cùng qua lối đi an toàn.', [
            ('Bài nhấn mạnh điều gì?', ['Cả nhà phối hợp để đi an toàn', 'Ai cũng muốn chạy nhanh', 'Vườn có nhiều hoa'], 0, 'Mỗi người làm một việc để giúp cả nhà đi an toàn.'),
            ('Câu nào tóm tắt phù hợp nhất?', ['Mọi người thi chạy trong vườn', 'Cả nhà giúp nhau qua lối ngập nước', 'Bố mua một chiếc ô'], 1, 'Bài kể cả nhà phối hợp đi qua lối đọng nước.')]),
    ],
}

lessons = []
labels = {'DETAIL': 'Tìm thông tin', 'SEQUENCE': 'Nhận biết trình tự', 'MAIN_IDEA': 'Xác định ý chính'}
def add_lesson(lesson_id, title, skill, level, content, questions, source=None):
    lesson = dict(id=lesson_id, title=title, skill=skill, skillLabel=labels[skill], level=level,
                  content=content, questions=[
                      dict(id=f'{lesson_id}-q{n}', version=1, prompt=prompt, options=options,
                           correctIndex=correct, explanation=explanation)
                      for n, (prompt, options, correct, explanation) in enumerate(questions, 1)
                  ])
    if source:
        lesson['source'] = source
    lessons.append(lesson)


for (skill, level), texts in groups.items():
    for index, (title, content, questions) in enumerate(texts, 1):
        add_lesson(f'{skill.lower()}-{level.lower()}-{index}', title, skill, level, content, questions)

# Page numbers refer to the printed textbook. The practice questions are original.
poems = [
    ('ban-tay-co-giao', 'Bàn tay cô giáo', 'Nguyễn Trọng Hoàn', 59, 'SEQUENCE', 'BASIC',
     "Một tờ giấy trắng\nCô gấp cong cong\nThoắt cái đã xong\nChiếc thuyền xinh quá!\n\nMột tờ giấy đỏ\nMềm mại tay cô\nMặt trời đã phô\nNhiều tia nắng toả.", [
        ("Cô dùng tờ giấy màu nào trước?", ["Đỏ", "Trắng", "Xanh"], 1, "Khổ đầu kể về tờ giấy trắng. Sang khổ sau cô mới dùng giấy đỏ."),
        ("Hình nào xuất hiện sau chiếc thuyền?", ["Mặt trời", "Cánh diều", "Đám mây"], 0, "Chiếc thuyền xuất hiện ở khổ đầu, mặt trời xuất hiện ở khổ sau.")]),
    ('ngay-em-vao-doi', 'Ngày em vào Đội', 'Xuân Quỳnh', 70, 'DETAIL', 'EXTENDED',
     "Chị đã qua tuổi Đoàn\nEm hôm nay vào Đội\nMàu khăn đỏ dắt em\nBước qua thời thơ dại.\n\nMàu khăn tuổi thiếu niên\nSuốt đời tươi thắm mãi\nNhư lời ru vời vợi\nChẳng bao giờ cách xa.", [
        ("Trong lời chị, điều gì dắt em bước qua thời thơ dại?", ["Lời ru", "Lá cờ", "Màu khăn đỏ"], 2, "Hai dòng cuối khổ đầu nói màu khăn đỏ dắt em bước qua thời thơ dại."),
        ("Ở khổ thứ hai, màu khăn được ví với điều gì?", ["Lời ru", "Ngọn lửa", "Ánh nắng"], 0, "Từ “như” nối hình ảnh màu khăn với lời ru.")]),
    ('nguong-cua', 'Ngưỡng cửa', 'Vũ Quần Phương', 82, 'SEQUENCE', 'EXTENDED',
     "Nơi ấy ai cũng quen\nNgay từ thời tấm bé\nKhi tay bà, tay mẹ\nCòn dắt vòng đi men.\n\nNơi bố mẹ ngày đêm\nLúc nào qua cũng vội\nNơi bạn bè chạy tới\nThường lúc nào cũng vui.\n\nNơi ấy đã đưa tôi\nBuổi đầu tiên đến lớp\nNay con đường xa tắp\nVẫn đang chờ tôi đi.", [
        ("Trước buổi đầu đến lớp, bạn nhỏ đã làm gì bên ngưỡng cửa?", ["Đi xa một mình", "Tập đi với bà và mẹ", "Đón các bạn vào lớp"], 1, "Từ thời tấm bé, bạn đã được bà và mẹ dắt đi men."),
        ("Dòng nào đưa lời kể từ buổi đầu đến lớp về hiện tại?", ["“Ngay từ thời tấm bé”", "“Nơi bạn bè chạy tới”", "“Nay con đường xa tắp”"], 2, "Từ “nay” chuyển lời kể về hiện tại, khi con đường vẫn đang chờ bạn bước tiếp.")]),
    ('khi-ca-nha-be-ti', 'Khi cả nhà bé tí', 'Huỳnh Mai Liên', 90, 'MAIN_IDEA', 'EXTENDED',
     "Khi bố còn bé tí\nCó thích lái ô tô\nCó say mê sửa đồ\nCó hay xem bóng đá?\n\nKhi mẹ còn bé tí\nCó mải ngồi cắm hoa\nThích ra chợ gần nhà\nTối khuya ôm cuốn sách?", [
        ("Em bé muốn biết điều gì về bố mẹ?", ["Ngày nhỏ bố mẹ thích làm gì", "Bố mẹ đang đi đâu", "Bố mẹ sẽ tặng quà gì"], 0, "Cả hai khổ đều hỏi về sở thích của bố hoặc mẹ khi còn bé."),
        ("Vì sao cả hai khổ đều kết thúc bằng dấu hỏi?", ["Em đang dặn bố mẹ", "Em tò mò về tuổi thơ của bố mẹ", "Em đang kể một việc đã biết rõ"], 1, "Em hình dung nhiều việc rồi hỏi, vì muốn biết bố mẹ hồi nhỏ ra sao.")]),
    ('toi-yeu-em-toi', 'Tôi yêu em tôi', 'Phạm Hổ', 104, 'MAIN_IDEA', 'BASIC',
     "Tôi yêu em tôi\nNó cười rúc rích\nMỗi khi tôi đùa\nNó vui, nó thích.", [
        ("Tình cảm nào nổi bật trong khổ thơ?", ["Lo lắng cho em", "Giận em", "Yêu thương em"], 2, "Bạn nhỏ nói mình yêu em và kể lại niềm vui khi hai bạn nhỏ chơi đùa."),
        ("Tên nào hợp với cả bốn dòng thơ?", ["Vui đùa cùng em", "Một buổi đến trường", "Chuyến đi xa"], 0, "Tiếng cười của em và trò đùa của bạn nhỏ cùng nói về niềm vui bên nhau.")]),
    ('con-duong-cua-be', 'Con đường của bé', 'Thanh Thảo', 124, 'DETAIL', 'BASIC',
     "Đường của chú phi công\nLẫn trong mây cao tít\nKhắp những vùng trời xanh\nNhững vì sao chi chít.\n\nĐường của chú hải quân\nMênh mông trên biển cả\nTới những vùng đảo xa\nVà những bờ bến lạ.", [
        ("Ai có con đường lẫn trong mây?", ["Chú hải quân", "Chú phi công", "Bác lái tàu"], 1, "Hai dòng đầu cho biết đường của chú phi công ở trong mây cao."),
        ("Con đường của chú hải quân đưa chú tới đâu?", ["Rừng sâu", "Đỉnh núi", "Đảo xa"], 2, "Khổ thơ thứ hai nhắc đến những vùng đảo xa và những bờ bến lạ.")]),
]
for slug, title, author, page, skill, level, excerpt, questions in poems:
    source = f'Trích thơ {author} · Tiếng Việt 3, tập một (Kết nối tri thức với cuộc sống), trang {page}.'
    add_lesson(f'poem-{slug}', title, skill, level, excerpt, questions, source)

target = Path(__file__).resolve().parents[1] / 'backend/src/main/resources/lessons.json'
target.write_text(json.dumps(lessons, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print(f"Created {len(lessons)} lessons / {sum(len(l['questions']) for l in lessons)} questions.")
