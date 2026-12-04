package com.aiproject.init.service.poster;

/**
 * AI 图片风格化接口。真实供应商与本地假实现都实现它，测试注入假实现。
 */
public interface AiImageClient {

    String name();

    /**
     * 对整张图做风格改写，保留人物与构图位置。
     *
     * @param source   原始图片字节
     * @param styleKey 风格标识：toon / aged / retro / tech
     * @param prompt   模板里的风格提示词
     * @return 风格化后的图片字节
     */
    byte[] stylize(byte[] source, String styleKey, String prompt);
}
