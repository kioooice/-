import type {
  Item,
  ItemNextAction,
  ItemProcessingStatus,
  ItemTransformDirection,
  UpdateItemProcessingInput,
} from "./types";

export type ProcessingCompleteness = "unprocessed" | "partial" | "processed";

export type ProcessingFieldKey = "problem" | "transformDirection" | "judgment" | "nextAction";

export type ProcessingFieldStatus = {
  key: ProcessingFieldKey;
  label: string;
  filled: boolean;
};

export type InboxFilter = "all" | "lowValue" | "unfinished" | "processing" | "output" | "discarded" | "savedOutput";

export type ItemProcessingAssessment = {
  completeness: ProcessingCompleteness;
  filledCount: number;
  totalCount: number;
  missingFields: ProcessingFieldStatus[];
  filledFields: ProcessingFieldStatus[];
};

const PROCESSING_FIELD_LABELS: Record<ProcessingFieldKey, string> = {
  problem: "关联问题",
  transformDirection: "可转化方向",
  judgment: "我的判断",
  nextAction: "下一步动作",
};

function hasText(value: string | null | undefined) {
  return Boolean(value?.trim());
}

function hasTransformDirection(value: ItemTransformDirection | string | null | undefined) {
  return hasText(value);
}

function hasNextAction(value: ItemNextAction | string | null | undefined) {
  return hasText(value);
}

export function hasSavedOutput(item: Pick<Item, "outputDraft">) {
  return hasText(item.outputDraft);
}

export function getItemProcessingInput(item: Item): UpdateItemProcessingInput {
  return {
    trigger: item.trigger ?? "",
    problem: item.problem ?? "",
    transformDirection: item.transformDirection ?? "",
    judgment: item.judgment ?? "",
    nextAction: item.nextAction ?? "",
    processingStatus: item.processingStatus ?? "inbox",
  };
}

export function assessItemProcessing(item: Pick<Item, "problem" | "transformDirection" | "judgment" | "nextAction">) {
  const fieldStatuses: ProcessingFieldStatus[] = [
    {
      key: "problem",
      label: PROCESSING_FIELD_LABELS.problem,
      filled: hasText(item.problem),
    },
    {
      key: "transformDirection",
      label: PROCESSING_FIELD_LABELS.transformDirection,
      filled: hasTransformDirection(item.transformDirection),
    },
    {
      key: "judgment",
      label: PROCESSING_FIELD_LABELS.judgment,
      filled: hasText(item.judgment),
    },
    {
      key: "nextAction",
      label: PROCESSING_FIELD_LABELS.nextAction,
      filled: hasNextAction(item.nextAction),
    },
  ];
  const filledFields = fieldStatuses.filter((field) => field.filled);
  const missingFields = fieldStatuses.filter((field) => !field.filled);
  const completeness: ProcessingCompleteness =
    filledFields.length === 0 ? "unprocessed" : missingFields.length === 0 ? "processed" : "partial";

  const assessment: ItemProcessingAssessment = {
    completeness,
    filledCount: filledFields.length,
    totalCount: fieldStatuses.length,
    missingFields,
    filledFields,
  };

  return assessment;
}

export function isLowValuePending(
  item: Pick<Item, "createdAt" | "processingStatus" | "problem" | "transformDirection" | "judgment" | "nextAction">,
  now = new Date()
) {
  const createdAt = new Date(item.createdAt);
  if (Number.isNaN(createdAt.getTime())) {
    return false;
  }

  if ((item.processingStatus ?? "inbox") !== "inbox") {
    return false;
  }

  const ageMs = now.getTime() - createdAt.getTime();
  const assessment = assessItemProcessing(item);
  return ageMs > 7 * 24 * 60 * 60 * 1000 && assessment.completeness !== "processed";
}

function getSourceMaterial(item: Item) {
  if (hasText(item.content)) {
    return item.content.trim();
  }

  if (hasText(item.sourceUrl)) {
    return item.sourceUrl.trim();
  }

  if (hasText(item.sourcePath)) {
    return item.sourcePath.trim();
  }

  return item.title.trim() || "待补充素材";
}

function getTopicTitle(item: Item) {
  return item.title.trim() || "待命名主题";
}

function getFriendlyValue(value: string | null | undefined, fallback: string) {
  return value?.trim() || fallback;
}

function getFriendlyNextAction(value: ItemNextAction | string | null | undefined) {
  switch (value) {
    case "write":
      return "写";
    case "use":
      return "用";
    case "ask":
      return "问";
    case "delete":
      return "删";
    default:
      return getFriendlyValue(value, "还没有补充下一步动作");
  }
}

function joinSections(title: string, sections: Array<[string, string]>) {
  return [title, ...sections.map(([label, value]) => `${label}\n${value}`)].join("\n\n");
}

export function buildOutputDraft(item: Item) {
  const title = getTopicTitle(item);
  const sourceMaterial = getSourceMaterial(item);
  const trigger = getFriendlyValue(item.trigger, "还没有补充为什么它值得处理");
  const problem = getFriendlyValue(item.problem, "还没有补充它解决什么问题");
  const judgment = getFriendlyValue(item.judgment, "还没有补充你的判断");
  const nextAction = getFriendlyNextAction(item.nextAction);
  const sourceSummary = `触发点：${trigger}\n素材：${sourceMaterial}`;

  switch (item.transformDirection) {
    case "article":
      return joinSections(`# ${title} 文章草稿`, [
        ["## 标题草案", title],
        ["## 核心观点", judgment],
        ["## 可展开段落", `围绕“${problem}”展开，先从“${trigger}”切入，再补充你想强调的具体论点。`],
        ["## 可用素材", sourceMaterial],
        ["## 下一步写作动作", nextAction],
      ]);
    case "project":
      return joinSections(`# ${title} 项目草稿`, [
        ["## 问题", problem],
        ["## 想法", judgment],
        ["## 最小动作", nextAction],
        ["## 风险", `当前主要依据：${trigger}\n素材边界：${sourceMaterial}`],
        ["## 下一步", nextAction],
      ]);
    case "document":
      return joinSections(`# ${title} 文档段落`, [
        ["## 可插入段落", `${judgment}\n\n这个段落主要回答：${problem}`],
        ["## 论点", judgment],
        ["## 依据", sourceMaterial],
        ["## 适用位置", `适合放在：${trigger}\n下一步：${nextAction}`],
      ]);
    case "prompt":
      return joinSections(`# ${title} 提示词草稿`, [
        ["## 目标", problem],
        ["## 上下文", `${sourceSummary}\n补充判断：${judgment}`],
        ["## 约束", judgment],
        ["## 输出格式", nextAction],
      ]);
    case "case":
      return joinSections(`# ${title} 案例草稿`, [
        ["## 背景", trigger],
        ["## 做法", sourceMaterial],
        ["## 启发", judgment],
        ["## 可复用点", nextAction],
      ]);
    case "opinion":
      return joinSections(`# ${title} 观点草稿`, [
        ["## 一句话判断", judgment],
        ["## 理由", `${problem}\n素材补充：${sourceMaterial}`],
        ["## 限制或反例", `触发来源：${trigger}`],
        ["## 可展开方向", nextAction],
      ]);
    case "todo":
      return joinSections(`# ${title} 待办草稿`, [
        ["## 动作", nextAction],
        ["## 目的", problem],
        ["## 优先级", judgment],
        ["## 下一步", `触发背景：${trigger}`],
      ]);
    default:
      return joinSections(`# ${title} 输出草稿`, [
        ["## 主题", title],
        ["## 核心内容", `当前判断：${judgment}\n关联问题：${problem}\n素材：${sourceMaterial}`],
        ["## 下一步动作", nextAction],
      ]);
  }
}

export function getInboxPriority(
  item: Pick<Item, "createdAt" | "processingStatus" | "problem" | "transformDirection" | "judgment" | "nextAction">,
  now = new Date()
) {
  if (isLowValuePending(item, now)) {
    return 0;
  }

  const assessment = assessItemProcessing(item);
  const status = (item.processingStatus ?? "inbox") as ItemProcessingStatus;

  if (status === "inbox") {
    return assessment.completeness === "processed" ? 2 : 1;
  }

  if (status === "processing") {
    return 3;
  }

  if (status === "output") {
    return 4;
  }

  if (status === "discarded") {
    return 5;
  }

  return 6;
}

export function matchesInboxFilter(
  item: Pick<
    Item,
    "createdAt" | "processingStatus" | "problem" | "transformDirection" | "judgment" | "nextAction" | "outputDraft"
  >,
  filter: InboxFilter,
  now = new Date()
) {
  const assessment = assessItemProcessing(item);
  const status = item.processingStatus ?? "inbox";

  switch (filter) {
    case "lowValue":
      return isLowValuePending(item, now);
    case "unfinished":
      return status !== "output" && status !== "discarded" && assessment.completeness !== "processed";
    case "processing":
      return status === "processing";
    case "output":
      return status === "output";
    case "discarded":
      return status === "discarded";
    case "savedOutput":
      return hasSavedOutput(item);
    default:
      return true;
  }
}

export function getTodayPriority(
  item: Pick<
    Item,
    "createdAt" | "processingStatus" | "problem" | "transformDirection" | "judgment" | "nextAction" | "outputDraft"
  >,
  now = new Date()
) {
  const status = item.processingStatus ?? "inbox";
  const assessment = assessItemProcessing(item);

  if (isLowValuePending(item, now)) {
    return 0;
  }

  if (status !== "output" && status !== "discarded" && assessment.completeness !== "processed") {
    return 1;
  }

  if (status === "processing" && !hasSavedOutput(item)) {
    return 2;
  }

  if (status === "inbox" && assessment.completeness === "unprocessed") {
    return 3;
  }

  if (status === "inbox") {
    return 4;
  }

  if (status === "processing") {
    return 5;
  }

  if (status === "output") {
    return 6;
  }

  return 7;
}
