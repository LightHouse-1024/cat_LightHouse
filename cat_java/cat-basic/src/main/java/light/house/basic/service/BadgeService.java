package light.house.basic.service;

import java.util.Map;

public interface BadgeService {
    Map<String, Object> getBadge(Map<String, Object> params);
    Map<String, Object> giveBadge(Map<String, Object> params);
    Map<String, Object> genBadgeCode(Map<String, Object> params);
}
