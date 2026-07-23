package light.house.basic.service;

import light.house.basic.entity.Cat;
import java.util.List;
import java.util.Map;

public interface CatService {
    List<Cat> list(Map<String, Object> where, Integer skip, Integer limit, Map<String, Object> sort);
    long count(Map<String, Object> where);
    Cat getById(String id);
    Cat getByCloudId(String cloudId);
    Map<String, Object> updateCat(Map<String, Object> data);
    Map<String, Object> updateCatRating(String catCloudId);
    Map<String, Object> getCatStats();
}
