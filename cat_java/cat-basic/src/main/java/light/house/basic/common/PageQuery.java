package light.house.basic.common;

import java.util.LinkedHashMap;
import java.util.Map;

public class PageQuery {

    private int page = 1;
    private int limit = 20;
    private String sortField;
    private String sortOrder;

    public int getPage() { return page; }
    public void setPage(int page) { this.page = Math.max(1, page); }
    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = Math.min(Math.max(1, limit), 1000); }
    public int getSkip() { return (page - 1) * limit; }

    public Map<String, Object> toPageMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("page", page); map.put("limit", limit); map.put("skip", getSkip());
        return map;
    }
}
