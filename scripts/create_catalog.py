"""Rebuild editable demo learning materials. Original short texts; not teacher-reviewed."""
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
for (skill, level), texts in groups.items():
    for index, (title, content, questions) in enumerate(texts, 1):
        lesson_id = f'{skill.lower()}-{level.lower()}-{index}'
        lessons.append(dict(id=lesson_id, title=title, skill=skill, skillLabel=labels[skill], level=level,
            content=content, questions=[dict(id=f'{lesson_id}-q{n}', version=1, prompt=q[0], options=q[1], correctIndex=q[2], explanation=q[3])
                for n, q in enumerate(questions, 1)]))
assert len(lessons) == 12
assert sum(len(l['questions']) for l in lessons) == 30
target = Path(__file__).resolve().parents[1] / 'backend/src/main/resources/lessons.json'
target.write_text(json.dumps(lessons, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print(f'Created {len(lessons)} lessons / 30 questions.')
