package light.house.basic.task;

import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.dao.mapper.PhotoMapper;
import light.house.basic.dao.mapper.PhotoRankMapper;
import light.house.basic.entity.Photo;
import light.house.basic.entity.PhotoRank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PhotoRankTask {

    private final PhotoMapper photoMapper;
    private final PhotoRankMapper photoRankMapper;

    /**
     * 每5分钟更新一次拍照月榜
     */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    public void updatePhotoRank() {
        try {
            LocalDate today = LocalDate.now();
            LocalDateTime firstDayOfMonth = today.withDayOfMonth(1).atStartOfDay();

            // 查询本月所有已审核照片的 _openid
            List<Photo> photos = photoMapper.selectList(
                new LambdaQueryWrapper<Photo>()
                    .eq(Photo::getVerified, 1)
                    .ge(Photo::getMdate, firstDayOfMonth)
            );

            // 按 openid 统计拍照数量
            Map<String, Map<String, Object>> stat = new HashMap<>();
            for (Photo photo : photos) {
                String openid = photo.getOpenid();
                if (openid == null || openid.isEmpty()) continue;
                stat.computeIfAbsent(openid, k -> {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("count", 0);
                    return entry;
                });
                Map<String, Object> entry = stat.get(openid);
                entry.put("count", (int) entry.get("count") + 1);
            }

            // 插入新的排名记录
            JSONObject statJson = new JSONObject();
            statJson.putAll(stat);

            PhotoRank rank = new PhotoRank();
            rank.setCloudId(generateObjectId());
            rank.setMdate(LocalDateTime.now());
            rank.setStat(statJson.toString());
            photoRankMapper.insert(rank);

            // 删除7天前的旧记录
            LocalDateTime weekAgo = today.minusDays(7).atStartOfDay();
            photoRankMapper.delete(
                new LambdaQueryWrapper<PhotoRank>()
                    .lt(PhotoRank::getMdate, weekAgo)
            );

            log.info("拍照月榜更新完成，本月照片数: {}，用户数: {}", photos.size(), stat.size());
        } catch (Exception e) {
            log.error("拍照月榜更新失败", e);
        }
    }

    private String generateObjectId() {
        long timestamp = System.currentTimeMillis() / 1000;
        int random = new java.util.Random().nextInt(0xFFFFFF);
        int counter = new java.util.Random().nextInt(0xFFFFFF);
        return String.format("%08x%06x%06x%04x", timestamp, random, counter, 0).substring(0, 24);
    }
}
