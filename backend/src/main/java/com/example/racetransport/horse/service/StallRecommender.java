package com.example.racetransport.horse.service;

import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.horse.entity.Horse;
import com.example.racetransport.horse.entity.StallType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Gợi ý và kiểm tra kích thước chuồng theo chiều cao, cân nặng của ngựa (logic thuần, không phụ thuộc Spring).
 *
 * <p>Công thức ƯỚC LƯỢNG tham khảo (không thay thế đánh giá của chuyên viên vận chuyển):
 * <pre>
 *   bề ngang thân  = 0,20 × chiều cao(cm) + 0,035 × cân nặng(kg)
 *   chuồng tối thiểu = bề ngang thân × 1,35   (chừa khoảng trống để ngựa đứng vững, giữ thăng bằng)
 * </pre>
 * Chuồng khuyến nghị là chuồng hẹp nhất đang hoạt động có bề rộng ≥ mức tối thiểu; ngựa cái kèm con luôn
 * khuyến nghị chuồng rộng nhất. Chưa nhập cân nặng thì ước lượng theo chiều cao (chỉ số cân nặng điển hình).
 */
public final class StallRecommender {

    public static final int MIN_HEIGHT_CM = 100;
    public static final int MAX_HEIGHT_CM = 220;
    public static final int MIN_WEIGHT_KG = 150;
    public static final int MAX_WEIGHT_KG = 1200;
    /** Chỉ số cân nặng = kg / (chiều cao tính bằng mét)^3; ngựa thật nằm trong khoảng này. */
    public static final double MIN_WEIGHT_INDEX = 70;
    public static final double MAX_WEIGHT_INDEX = 190;
    private static final double TYPICAL_WEIGHT_INDEX = 115;
    private static final double CLEARANCE_FACTOR = 1.35;

    private StallRecommender() { }

    /** Kết quả tính nhu cầu chuồng. */
    public record Need(int bodyWidthCm, int requiredWidthCm, int weightKg, boolean weightEstimated, boolean withFoal) { }

    /** Kiểm tra khoảng giá trị và độ hợp lý giữa chiều cao – cân nặng; ném 400 nếu không hợp lệ. */
    public static void validateBody(Integer heightCm, Integer weightKg) {
        if (heightCm != null && (heightCm < MIN_HEIGHT_CM || heightCm > MAX_HEIGHT_CM)) {
            throw new BadRequestException("Chiều cao phải từ " + MIN_HEIGHT_CM + " đến " + MAX_HEIGHT_CM + " cm");
        }
        if (weightKg != null && (weightKg < MIN_WEIGHT_KG || weightKg > MAX_WEIGHT_KG)) {
            throw new BadRequestException("Cân nặng phải từ " + MIN_WEIGHT_KG + " đến " + MAX_WEIGHT_KG + " kg");
        }
        if (heightCm != null && weightKg != null) {
            double index = weightIndex(heightCm, weightKg);
            if (index < MIN_WEIGHT_INDEX) {
                throw new BadRequestException("Cân nặng " + weightKg + " kg quá thấp so với chiều cao " + heightCm
                        + " cm. Vui lòng kiểm tra lại số liệu.");
            }
            if (index > MAX_WEIGHT_INDEX) {
                throw new BadRequestException("Cân nặng " + weightKg + " kg quá cao so với chiều cao " + heightCm
                        + " cm. Vui lòng kiểm tra lại số liệu.");
            }
        }
    }

    public static double weightIndex(int heightCm, int weightKg) {
        double m = heightCm / 100.0;
        return weightKg / (m * m * m);
    }

    /** Cân nặng ước lượng theo chiều cao khi khách chưa nhập. */
    public static int estimateWeightKg(int heightCm) {
        double m = heightCm / 100.0;
        long w = Math.round(TYPICAL_WEIGHT_INDEX * m * m * m);
        return (int) Math.max(MIN_WEIGHT_KG, Math.min(MAX_WEIGHT_KG, w));
    }

    /** Tính nhu cầu chuồng. Chiều cao bắt buộc; cân nặng có thể null (sẽ ước lượng). */
    public static Need need(int heightCm, Integer weightKg, boolean withFoal) {
        validateBody(heightCm, weightKg);
        boolean estimated = weightKg == null;
        int weight = estimated ? estimateWeightKg(heightCm) : weightKg;
        double body = 0.20 * heightCm + 0.035 * weight;
        int required = (int) Math.ceil(body * CLEARANCE_FACTOR);
        return new Need((int) Math.round(body), required, weight, estimated, withFoal);
    }

    /** Chọn chuồng khuyến nghị trong danh sách chuồng đang hoạt động (đã sắp xếp theo thứ tự hiển thị). */
    public static StallType pick(List<StallType> activeStalls, Need need) {
        if (activeStalls == null || activeStalls.isEmpty()) {
            throw new BadRequestException("Chưa có loại chuồng nào đang hoạt động");
        }
        List<StallType> byWidth = new ArrayList<>(activeStalls);
        byWidth.sort(Comparator.comparing(StallType::getWidthCm));
        if (need.withFoal()) {
            return byWidth.get(byWidth.size() - 1);
        }
        for (StallType s : byWidth) {
            if (s.getWidthCm() >= need.requiredWidthCm()) {
                return s;
            }
        }
        return byWidth.get(byWidth.size() - 1);
    }

    /** Lý do hiển thị cho người dùng. */
    public static List<String> reasons(int heightCm, Need need) {
        List<String> out = new ArrayList<>();
        out.add("Chiều cao " + heightCm + " cm, cân nặng " + need.weightKg() + " kg"
                + (need.weightEstimated() ? " (ước lượng)" : "") + " → bề ngang thân khoảng " + need.bodyWidthCm() + " cm.");
        out.add("Chuồng cần tối thiểu khoảng " + need.requiredWidthCm() + " cm để ngựa đứng vững và xoay trở.");
        if (need.withFoal()) {
            out.add("Ngựa cái kèm con cần chuồng rộng nhất (hộp riêng).");
        }
        return out;
    }

    /**
     * Không cho chọn chuồng chật hơn mức tối thiểu khi hồ sơ ngựa có đủ chiều cao và cân nặng.
     * Hồ sơ cũ thiếu số liệu được bỏ qua để không chặn dữ liệu sẵn có.
     */
    public static void requireFits(Horse horse, StallType stall) {
        if (horse.getHeightCm() == null || horse.getWeightKg() == null) {
            return;
        }
        Need need = need(horse.getHeightCm(), horse.getWeightKg(), false);
        if (stall.getWidthCm() < need.requiredWidthCm()) {
            throw new BadRequestException("Chuồng \"" + stall.getName() + "\" (" + stall.getWidthCm() + " cm) quá chật cho ngựa "
                    + horse.getRegisteredName() + " (" + horse.getHeightCm() + " cm, " + horse.getWeightKg()
                    + " kg), cần tối thiểu khoảng " + need.requiredWidthCm() + " cm. Vui lòng chọn chuồng rộng hơn.");
        }
    }
}
