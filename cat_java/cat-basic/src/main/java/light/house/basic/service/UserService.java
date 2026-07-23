package light.house.basic.service;

import light.house.basic.entity.User;
import java.util.Map;

public interface UserService {
    Map<String, String> login(String code);
    Map<String, Object> getUserInfo(String openid);
    User getUserByOpenid(String openid);
    void updateUser(String openid, Map<String, Object> user);
    void updateRole(String openid, int role);
    void updateFollowCats(String openid, String updateCmd, String catId);
    Map<String, Object> getUserStats(String openid);
}
