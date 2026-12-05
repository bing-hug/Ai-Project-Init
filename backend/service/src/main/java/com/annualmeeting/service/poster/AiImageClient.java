package com.annualmeeting.service.poster;

import java.util.List;

/**
 * AI 图片生成接口。真实供应商与本地假实现都实现它，测试注入假实现。
 */
public interface AiImageClient {

    String name();

    /**
     * 以打卡照为人物主体，按服装、背景参考图重绘一张海报。
     *
     * @param source     打卡原图字节（图 1）
     * @param references 参考图字节，顺序为服装（图 2）、背景（图 3）
     * @param prompt     描述人物保留、换装、换背景与输出要求的完整提示词
     * @return 生成后的图片字节
     */
    byte[] stylize(byte[] source, List<byte[]> references, String prompt);
}
