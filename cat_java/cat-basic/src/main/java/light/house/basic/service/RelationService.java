package light.house.basic.service;

import java.util.Map;

public interface RelationService {
    Map<String, Object> operate(Map<String, Object> params);
    Map<String, Object> manageRules(Map<String, Object> params);
}
