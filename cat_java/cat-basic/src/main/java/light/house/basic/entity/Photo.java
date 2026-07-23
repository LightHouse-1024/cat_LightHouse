package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("photo")
public class Photo {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String catId;
    private String userId;

    @TableField("_openid")
    @JsonProperty("_openid")
    private String openid;

    private String photoId;
    private String photoFileId;
    private String photoCompressed;
    private String photoWatermark;
    private Integer verified;
    private Integer best;
    private String shootingDate;
    private String photographer;
    private String manager;
    private Integer likeCount;
    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
