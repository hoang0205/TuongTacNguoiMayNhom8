package vn.edu.uet.learning;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Experimental reranker only. No changes to deployed weights or scoring. */
class SequenceProbeTest {
    static int experimental(String prompt, List<String> lines) {
        int original = AdviceRanker.select(prompt, lines, 0);
        String q = prompt.toLowerCase(Locale.ROOT);
        String[] markers;
        if (q.matches(".*(cuối cùng|bước cuối|sau cùng).*")) markers = new String[]{"cuối cùng", "sau cùng", "sau hết"};
        else if (q.matches(".*(đầu tiên|trước hết|bước đầu).*")) markers = new String[]{"đầu tiên","trước hết","ban đầu"};
        else return original;
        List<Integer> candidates = new ArrayList<>();
        for (int i=0; i<lines.size(); i++) {
            String line = lines.get(i).strip().toLowerCase(Locale.ROOT);
            if (Arrays.stream(markers).anyMatch(line::startsWith)) candidates.add(i);
        }
        return candidates.size()==1 ? candidates.get(0) : original;
    }

    @Test @EnabledIfSystemProperty(named="may.evaluate", matches="true")
    void pairedProbe() throws Exception {
        String[] cases = {
            "Đầu tiên, Lan rửa tay. Lan thái lê. Sau cùng, Lan bày lê ra đĩa.|Lan làm gì ở bước cuối?|3|Lan thái quả gì?|2",
            "Trước hết, Bình chọn giấy. Bình vẽ cá. Cuối cùng, bạn tô màu.|Sau cùng Bình làm gì?|3|Bình vẽ con gì?|2",
            "Ban đầu, An xếp ghế. An lau bàn. Sau hết, bạn quét lớp.|Việc cuối cùng An làm là gì?|3|An lau gì?|2",
            "Đầu tiên, Hà tưới cây. Bạn nhổ cỏ. Hà đem bình vào nhà.|Hà làm gì sau cùng?|3|Ai đem bình vào nhà?|3",
            "Trước hết, Na gấp giấy. Na cắt hình. Sau cùng, em dán hình lên vở.|Việc đầu tiên Na làm là gì?|1|Na dán hình lên đâu?|3",
            "Mai đến bếp. Đầu tiên, em vo gạo. Sau cùng, Mai bật nồi.|Mai làm gì trước hết khi nấu cơm?|2|Mai bật gì?|3",
            "Tổ em đến sân. Trước hết, các bạn chia đội. Tổ em thi kéo co.|Bước đầu tiên của tổ em là gì?|2|Tổ em thi môn gì?|3",
            "Bé muốn trồng hoa. Ban đầu, bà xới đất. Bé gieo hạt.|Bà làm gì trước hết?|2|Ai gieo hạt?|3",
            "Lan và mẹ đi chợ. Mẹ mua cá. Cuối cùng, Lan trả tiền.|Ai trả tiền ở bước cuối?|3|Mẹ mua gì?|2",
            "Đầu tiên, An bật đèn. An mở sách. Sau cùng, An đọc thơ.|An làm gì sau cùng?|3|An mở gì?|2",
            "An về đích cuối cùng. An nhận nước. Cuối cùng, cả lớp chụp ảnh.|Ai về đích cuối cùng?|1|Cả lớp làm gì?|3",
            "Trước hết, tổ một hát. Tổ hai đọc thơ. Sau cùng, tổ ba múa.|Tổ nào đọc thơ trước tiết mục cuối cùng?|2|Tổ nào múa?|3"
        };
        List<String> rows = new ArrayList<>(List.of("story,kind,question,gold,original,experimental"));
        for (int i=0;i<cases.length;i++) {
            var a=cases[i].split("\\|");
            var lines=List.of(a[0].split("[.]"));
            for(int j=1;j<=3;j+=2) rows.add((i+1)+","+(j==1?"temporal":"control")+",\""+a[j]+"\","+a[j+1]+","+
                (1+AdviceRanker.select(a[j],lines,0))+","+(1+experimental(a[j],lines)));
        }
        Files.write(Files.createDirectories(Path.of("target/ai-evaluation")).resolve("sequence.csv"),rows);
    }
}
