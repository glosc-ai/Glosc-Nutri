<script setup lang="ts">
import {
    ShieldCheck,
    Database,
    Camera,
    CreditCard,
    Lock,
    Mail,
    RefreshCw,
    AlertTriangle,
} from "lucide-vue-next";

const runtimeConfig = useRuntimeConfig();
const appName = runtimeConfig.public.appName || "Glosc Nutri";

const lastUpdated = "2026-02-12";
const contactUrl = "https://nutri.gloscai.com";

useHead({
    title: `隐私权政策 - ${appName}`,
    meta: [
        {
            name: "description",
            content:
                "了解 Glosc Nutri 如何收集、使用、共享与保护你的个人信息，以及你可行使的权利。",
        },
    ],
});
</script>

<template>
    <div class="container mx-auto max-w-4xl py-10">
        <div class="space-y-3">
            <div
                class="inline-flex items-center rounded-full border border-brand/20 bg-brand/5 px-3 py-1 text-xs font-medium text-brand"
            >
                <ShieldCheck class="mr-1.5 size-3.5" />
                隐私权政策
            </div>
            <h1 class="text-3xl font-bold tracking-tight text-foreground">
                {{ appName }} 隐私权政策
            </h1>
            <p class="text-sm text-muted-foreground">
                最近更新：{{ lastUpdated }}
            </p>
            <p class="text-muted-foreground leading-relaxed">
                本隐私权政策说明我们（“Glosc AI”或“我们”）在你使用
                {{
                    appName
                }}（以下简称“本服务”）时，如何收集、使用、共享与保护你的信息。
                我们参考并遵循 Google Play
                关于“隐私权、欺骗行为和设备滥用”的要求：透明告知、最小必要、用途一致、可控可选。
            </p>
        </div>

        <div class="mt-8 grid gap-6">
            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <Database class="size-5 text-primary" />
                        我们收集哪些信息
                    </CardTitle>
                    <CardDescription>
                        我们仅收集提供与改进服务所必需的信息。
                    </CardDescription>
                </CardHeader>
                <CardContent class="space-y-4 leading-relaxed">
                    <div class="space-y-2">
                        <h3 class="font-semibold">1) 你主动提供的信息</h3>
                        <ul
                            class="list-disc pl-5 space-y-1 text-muted-foreground"
                        >
                            <li>
                                账户信息：邮箱、登录凭据（密码以不可逆方式存储，不会以明文保存）。
                            </li>
                            <li>
                                个人资料（可选）：昵称、头像、性别、年龄、身高体重、活动水平等，用于个性化计算与建议。
                            </li>
                            <li>
                                记录内容：你创建的饮食记录（食物名称、重量/份量、营养数据、就餐时间、餐次类型等）。
                            </li>
                            <li>
                                你上传的内容：当你使用“拍照识别/图片识别”或“文本识别”功能时，你提供的图片或文字描述。
                            </li>
                        </ul>
                    </div>

                    <Separator />

                    <div class="space-y-2">
                        <h3 class="font-semibold">
                            2) 我们在提供服务时自动生成的信息
                        </h3>
                        <ul
                            class="list-disc pl-5 space-y-1 text-muted-foreground"
                        >
                            <li>
                                设备与日志信息：例如 IP
                                地址、浏览器/运行环境信息、请求时间、错误堆栈与诊断日志，用于安全与故障排查。
                            </li>
                            <li>
                                会话与安全信息：用于登录态维持与安全校验的令牌/
                                Cookie（如适用）。
                            </li>
                        </ul>
                    </div>

                    <Separator />

                    <div class="space-y-2">
                        <h3 class="font-semibold">
                            3) 付款与订阅相关信息（如适用）
                        </h3>
                        <ul
                            class="list-disc pl-5 space-y-1 text-muted-foreground"
                        >
                            <li>
                                订单与状态：我们会处理订单号、订阅方案、支付状态等，用于开通/续费与对账。
                            </li>
                            <li>
                                第三方支付：支付通常由第三方支付机构处理；我们不会在本服务中收集你的银行卡完整信息。
                            </li>
                        </ul>
                    </div>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <ShieldCheck class="size-5 text-primary" />
                        我们如何使用信息
                    </CardTitle>
                    <CardDescription>
                        仅在与你选择的功能一致的范围内使用。
                    </CardDescription>
                </CardHeader>
                <CardContent
                    class="space-y-3 text-muted-foreground leading-relaxed"
                >
                    <ul class="list-disc pl-5 space-y-1">
                        <li>
                            创建与管理账户、完成登录与验证（包括发送邮箱验证码）。
                        </li>
                        <li>
                            提供核心功能：饮食记录、营养统计、个性化建议与报告生成。
                        </li>
                        <li>
                            进行 AI
                            分析：将你提供的图片/文本转换为结构化食物条目与营养估算（仅用于你发起的识别请求）。
                        </li>
                        <li>
                            处理订阅与支付（如适用）：创建订单、查询支付结果、开通会员权益。
                        </li>
                        <li>
                            安全与合规：防止欺诈、滥用、恶意请求，保护用户与系统安全。
                        </li>
                        <li>改进服务：分析故障与性能问题，优化产品体验。</li>
                    </ul>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <Camera class="size-5 text-primary" />
                        关于图片/相机与 AI 识别
                    </CardTitle>
                    <CardDescription>
                        我们不会在你不知情的情况下后台采集相机内容。
                    </CardDescription>
                </CardHeader>
                <CardContent
                    class="space-y-4 text-muted-foreground leading-relaxed"
                >
                    <div class="space-y-2">
                        <p>
                            当你使用“拍照/上传图片识别”时，图片会被上传到我们的服务器用于完成识别请求，并可能被转发给第三方
                            AI 模型服务提供方进行分析。 目前本服务的 AI
                            能力可能使用第三方大模型（例如 Google
                            Gemini）完成结构化解析。
                        </p>
                        <ul class="list-disc pl-5 space-y-1">
                            <li>
                                <span class="font-medium text-foreground"
                                    >用途限制：</span
                                >
                                图片/文本仅用于你发起的识别与生成建议，不会用于向你展示定向广告。
                            </li>
                            <li>
                                <span class="font-medium text-foreground"
                                    >最小必要：</span
                                >
                                我们只在请求所需范围内处理内容，并尽量避免收集与营养分析无关的信息。
                            </li>
                            <li>
                                <span class="font-medium text-foreground"
                                    >可替代方案：</span
                                >
                                你可以选择手动录入或使用文本描述识别，避免上传图片。
                            </li>
                        </ul>
                    </div>

                    <div class="rounded-lg border bg-card/50 p-4">
                        <div class="flex items-start gap-3">
                            <AlertTriangle
                                class="mt-0.5 size-5 text-muted-foreground"
                            />
                            <div class="space-y-1">
                                <p class="font-medium text-foreground">
                                    请勿上传敏感或不必要的个人信息
                                </p>
                                <p class="text-sm">
                                    例如身份证件、银行卡、含有清晰人脸的照片等。若你上传此类内容，可能会增加隐私风险。
                                </p>
                            </div>
                        </div>
                    </div>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <CreditCard class="size-5 text-primary" />
                        我们如何共享信息
                    </CardTitle>
                    <CardDescription>
                        我们不会出售你的个人信息。
                    </CardDescription>
                </CardHeader>
                <CardContent
                    class="space-y-3 text-muted-foreground leading-relaxed"
                >
                    <p>
                        我们仅在以下情形与第三方共享必要信息，并要求其按适用法律与合同约定保护数据：
                    </p>
                    <ul class="list-disc pl-5 space-y-1">
                        <li>
                            <span class="font-medium text-foreground"
                                >AI 服务提供方：</span
                            >
                            为完成你发起的识别/生成请求，可能需要向模型服务提供方传输你提供的图片/文本及必要的上下文。
                        </li>
                        <li>
                            <span class="font-medium text-foreground"
                                >邮件服务提供方：</span
                            >
                            用于发送注册/登录验证码等通知。
                        </li>
                        <li>
                            <span class="font-medium text-foreground"
                                >支付服务提供方：</span
                            >
                            用于完成支付与获取支付结果（如适用）。
                        </li>
                        <li>
                            <span class="font-medium text-foreground"
                                >法律与合规要求：</span
                            >
                            在法律法规要求、司法/执法机构合法请求或保护我们与用户权利安全时。
                        </li>
                    </ul>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <Lock class="size-5 text-primary" />
                        数据安全与保留
                    </CardTitle>
                </CardHeader>
                <CardContent
                    class="space-y-3 text-muted-foreground leading-relaxed"
                >
                    <ul class="list-disc pl-5 space-y-1">
                        <li>
                            我们采用合理的技术与管理措施保护数据（例如鉴权控制、传输加密、最小权限访问、审计与异常监测）。
                        </li>
                        <li>
                            我们只在实现本政策所述目的所需期间保留信息，或按法律法规要求保留。
                        </li>
                        <li>
                            邮箱验证码等安全验证信息通常会在较短时间内自动失效。
                        </li>
                    </ul>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <RefreshCw class="size-5 text-primary" />
                        你的权利与选择
                    </CardTitle>
                    <CardDescription>
                        你可以管理资料与记录，并请求我们协助处理。
                    </CardDescription>
                </CardHeader>
                <CardContent
                    class="space-y-3 text-muted-foreground leading-relaxed"
                >
                    <ul class="list-disc pl-5 space-y-1">
                        <li>
                            访问与更正：你可以在“个人资料”等页面查看并更新你的信息。
                        </li>
                        <li>
                            删除：你可以删除部分内容（如饮食记录）。如需删除账户或更多数据，可联系我们协助处理。
                        </li>
                        <li>
                            撤回与拒绝：你可以选择不使用图片识别功能，或改为手动/文本录入。
                        </li>
                        <li>
                            如你认为我们对信息的处理不符合适用法律，你也可以向监管机构提出投诉或举报。
                        </li>
                    </ul>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <ShieldCheck class="size-5 text-primary" />
                        未成年人隐私
                    </CardTitle>
                </CardHeader>
                <CardContent
                    class="space-y-2 text-muted-foreground leading-relaxed"
                >
                    <p>
                        本服务面向一般用户提供。我们不会在明知的情况下收集未成年人（以适用法律规定为准）的个人信息。
                        如果你认为未成年人向我们提供了个人信息，请尽快联系我们，我们将采取合理措施进行核实与处理。
                    </p>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <Lock class="size-5 text-primary" />
                        第三方服务与链接
                    </CardTitle>
                </CardHeader>
                <CardContent
                    class="space-y-2 text-muted-foreground leading-relaxed"
                >
                    <p>
                        本服务可能集成第三方服务（例如 AI
                        模型服务、支付服务、邮件服务等）或包含指向第三方网站的链接。
                        这些第三方会根据其各自的隐私政策处理信息。我们建议你在使用前阅读相应第三方的隐私条款。
                    </p>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle class="flex items-center gap-2">
                        <Mail class="size-5 text-primary" />
                        联系我们
                    </CardTitle>
                </CardHeader>
                <CardContent
                    class="space-y-3 text-muted-foreground leading-relaxed"
                >
                    <p>
                        如你对本隐私权政策、你的个人信息或数据安全有任何问题、建议或请求，请通过我们的官方网站与我们联系：
                    </p>
                    <p>
                        <a
                            :href="contactUrl"
                            target="_blank"
                            rel="noopener noreferrer"
                            class="text-brand hover:underline"
                        >
                            {{ contactUrl }}
                        </a>
                    </p>
                    <p class="text-sm">
                        为保护你的账户安全，我们可能会要求你提供必要信息以验证身份。
                    </p>
                </CardContent>
            </Card>

            <Card>
                <CardHeader>
                    <CardTitle>关于欺骗行为与设备滥用的承诺</CardTitle>
                    <CardDescription>
                        我们致力于提供透明、可控、非误导的产品体验。
                    </CardDescription>
                </CardHeader>
                <CardContent
                    class="space-y-3 text-muted-foreground leading-relaxed"
                >
                    <ul class="list-disc pl-5 space-y-1">
                        <li>
                            不进行欺骗性行为：不伪装功能、不隐藏收费、不误导用户提供与功能无关的数据。
                        </li>
                        <li>
                            不滥用设备能力：不会在后台偷偷调用相机/麦克风，不会未经你同意读取通讯录或短信等与本服务无关的数据。
                        </li>
                        <li>
                            不进行恶意行为：不植入恶意代码、不进行未授权的系统修改、不使用本服务从事违法活动。
                        </li>
                    </ul>
                </CardContent>
            </Card>
        </div>

        <div class="mt-10 text-xs text-muted-foreground">
            <p>
                我们可能会不时更新本政策并在此页面展示最新版本。若更新对你的权利义务有重大影响，我们会以适当方式进行提示。
            </p>
        </div>
    </div>
</template>
