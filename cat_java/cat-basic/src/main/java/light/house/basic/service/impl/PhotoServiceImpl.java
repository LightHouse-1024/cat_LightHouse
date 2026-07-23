package light.house.basic.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import light.house.basic.dao.mapper.CatMapper;
import light.house.basic.dao.mapper.PhotoMapper;
import light.house.basic.entity.Cat;
import light.house.basic.entity.Photo;
import light.house.basic.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PhotoServiceImpl implements PhotoService {

    private final PhotoMapper photoMapper;
    private final CatMapper catMapper;

    @Override
    public Map<String, Object> managePhoto(Map<String, Object> params) {
        String type = String.valueOf(params.getOrDefault("type", params.getOrDefault("operation", "")));
        @SuppressWarnings("unchecked")
        Map<String, Object> photoData = (Map<String, Object>) params.getOrDefault("photo", new LinkedHashMap<>());
        String photoCloudId = String.valueOf(photoData.getOrDefault("_id", params.getOrDefault("photo_id", "")));

        switch (type) {
            case "check": {
                boolean best = Boolean.parseBoolean(String.valueOf(params.getOrDefault("best", false)));
                verifyAndSetBest(photoCloudId, best, String.valueOf(params.getOrDefault("openid", "")));
                // 更新猫的最新照片时间
                String catId = String.valueOf(photoData.getOrDefault("cat_id", ""));
                if (!catId.isEmpty()) updateMphoto(catId);
                recountBestPhotos(catId);
                break;
            }
            case "verify": {
                boolean verified = Boolean.parseBoolean(String.valueOf(params.get("verified")));
                verifyPhoto(photoCloudId, verified);
                break;
            }
            case "setBest": {
                boolean best = Boolean.parseBoolean(String.valueOf(params.get("best")));
                setBest(photoCloudId, best);
                String catId2 = String.valueOf(photoData.getOrDefault("cat_id", ""));
                if (!catId2.isEmpty()) recountBestPhotos(catId2);
                break;
            }
            case "delete": {
                String catId3 = String.valueOf(photoData.getOrDefault("cat_id", ""));
                boolean wasBest = Boolean.parseBoolean(String.valueOf(photoData.getOrDefault("best", false)));
                deletePhoto(photoCloudId);
                if (wasBest && !catId3.isEmpty()) recountBestPhotos(catId3);
                break;
            }
            case "setPher": {
                String photographer = String.valueOf(params.getOrDefault("photographer", ""));
                setPhotographer(photoCloudId, photographer);
                break;
            }
            case "setProcess": {
                String compressed = String.valueOf(params.getOrDefault("compressed", ""));
                String watermark = String.valueOf(params.getOrDefault("watermark", ""));
                setProcessed(photoCloudId, compressed, watermark);
                break;
            }
            case "list": return listPhotos(params);
            default: throw new RuntimeException("未知的 photo 操作: " + type);
        }
        return Map.of("ok", true);
    }

    private void verifyAndSetBest(String cloudId, boolean best, String managerOpenid) {
        Photo photo = photoMapper.selectOne(new LambdaQueryWrapper<Photo>().eq(Photo::getCloudId, cloudId));
        if (photo == null) throw new RuntimeException("照片不存在");
        photo.setVerified(1);
        photo.setBest(best ? 1 : 0);
        photo.setMdate(LocalDateTime.now());
        photoMapper.updateById(photo);
    }

    private void deletePhoto(String cloudId) {
        Photo photo = photoMapper.selectOne(new LambdaQueryWrapper<Photo>().eq(Photo::getCloudId, cloudId));
        if (photo == null) throw new RuntimeException("照片不存在");
        photoMapper.deleteById(photo.getId());
    }

    private void setPhotographer(String cloudId, String photographer) {
        Photo photo = photoMapper.selectOne(new LambdaQueryWrapper<Photo>().eq(Photo::getCloudId, cloudId));
        if (photo == null) throw new RuntimeException("照片不存在");
        photo.setPhotographer(photographer);
        photo.setPhotoCompressed("");
        photo.setPhotoWatermark("");
        photo.setMdate(LocalDateTime.now());
        photoMapper.updateById(photo);
    }

    private void setProcessed(String cloudId, String compressed, String watermark) {
        Photo photo = photoMapper.selectOne(new LambdaQueryWrapper<Photo>().eq(Photo::getCloudId, cloudId));
        if (photo == null) throw new RuntimeException("照片不存在");
        photo.setPhotoCompressed(compressed);
        photo.setPhotoWatermark(watermark);
        photo.setMdate(LocalDateTime.now());
        photoMapper.updateById(photo);
    }

    private void updateMphoto(String catCloudId) {
        Cat cat = catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, catCloudId));
        if (cat != null) {
            cat.setMphoto(LocalDateTime.now());
            catMapper.updateById(cat);
        }
    }

    private void recountBestPhotos(String catCloudId) {
        Long count = photoMapper.selectCount(new LambdaQueryWrapper<Photo>()
                .eq(Photo::getCatId, catCloudId)
                .eq(Photo::getVerified, 1)
                .eq(Photo::getBest, 1));
        Cat cat = catMapper.selectOne(new LambdaQueryWrapper<Cat>().eq(Cat::getCloudId, catCloudId));
        if (cat != null) {
            cat.setPhotoCountBest(count != null ? count.intValue() : 0);
            catMapper.updateById(cat);
        }
    }

    private void verifyPhoto(String cloudId, boolean verified) {
        Photo photo = photoMapper.selectOne(new LambdaQueryWrapper<Photo>().eq(Photo::getCloudId, cloudId));
        if (photo == null) throw new RuntimeException("照片不存在");
        photo.setVerified(verified ? 1 : 0);
        photo.setMdate(LocalDateTime.now());
        photoMapper.updateById(photo);
    }

    private void setBest(String cloudId, boolean best) {
        Photo photo = photoMapper.selectOne(new LambdaQueryWrapper<Photo>().eq(Photo::getCloudId, cloudId));
        if (photo == null) throw new RuntimeException("照片不存在");
        photo.setBest(best ? 1 : 0);
        photo.setMdate(LocalDateTime.now());
        photoMapper.updateById(photo);
    }

    private Map<String, Object> listPhotos(Map<String, Object> params) {
        LambdaQueryWrapper<Photo> wrapper = new LambdaQueryWrapper<>();
        if (params.containsKey("cat_id")) wrapper.eq(Photo::getCatId, params.get("cat_id"));
        if (params.containsKey("verified")) wrapper.eq(Photo::getVerified, params.get("verified"));
        if (params.containsKey("best")) wrapper.eq(Photo::getBest, params.get("best"));
        wrapper.orderByDesc(Photo::getMdate);

        int skip = Integer.parseInt(String.valueOf(params.getOrDefault("skip", 0)));
        int limit = Integer.parseInt(String.valueOf(params.getOrDefault("limit", 20)));
        wrapper.last("LIMIT " + skip + "," + limit);
        return Map.of("result", photoMapper.selectList(wrapper));
    }

    @Override
    public Map<String, Object> getUploadUrl(String openid, String fileName) {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("key", "photos/" + openid + "/" + fileName);
        formData.put("success_action_status", "200");
        result.put("formData", formData);
        result.put("postURL", "https://your-cos-bucket.cos.ap-beijing.myqcloud.com/");
        return result;
    }

    @Override
    public Map<String, Object> getTempCOS() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, String> credentials = new LinkedHashMap<>();
        credentials.put("TmpSecretId", "temp-secret-id");
        credentials.put("TmpSecretKey", "temp-secret-key");
        credentials.put("Token", "temp-token");
        result.put("Credentials", credentials);
        // COS SDK 要求 ExpiredTime 为 10 位 Unix 时间戳（秒）
        long expireSeconds = System.currentTimeMillis() / 1000 + 7200;
        result.put("ExpiredTime", expireSeconds);
        // 前端需要 Expiration 用于缓存过期判断（ISO 日期字符串）
        result.put("Expiration", java.time.Instant.ofEpochSecond(expireSeconds).toString());
        return result;
    }
}
