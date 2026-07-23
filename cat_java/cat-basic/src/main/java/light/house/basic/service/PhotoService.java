package light.house.basic.service;

import java.util.Map;

public interface PhotoService {
    Map<String, Object> managePhoto(Map<String, Object> params);
    Map<String, Object> getUploadUrl(String openid, String fileName);
    Map<String, Object> getTempCOS();
}
