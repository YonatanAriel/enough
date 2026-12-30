import type { Rule, RuleSet, SectionId } from "../../core/types";
import { ask } from "../../messages";
import { read, save } from "../../storage/store";

/** Every change starts from what is saved now, so two open settings pages can't undo each other. */
async function change(edit: (rules: RuleSet) => Partial<RuleSet>): Promise<void> {
  const { laptopRules } = await read("laptopRules");
  await save({ laptopRules: { ...laptopRules, ...edit(laptopRules) } });
}

/** Adds the rule, or replaces the one with the same id. */
export const putRule = (rule: Rule) =>
  change(({ rules }) => ({
    rules: rules.some(({ id }) => id === rule.id) ? rules.map((old) => (old.id === rule.id ? rule : old)) : [...rules, rule],
  }));

export const deleteRule = (id: string) => change(({ rules }) => ({ rules: rules.filter((rule) => rule.id !== id) }));

export const switchRule = (id: string, enabled: boolean) =>
  change(({ rules }) => ({ rules: rules.map((rule) => (rule.id === id ? { ...rule, enabled } : rule)) }));

export const switchSection = (id: SectionId, on: boolean) =>
  change(({ sections }) => ({ sections: on ? [...new Set([...sections, id])] : sections.filter((other) => other !== id) }));

export const setDayStart = (dayStartMinute: number) => change(() => ({ dayStartMinute }));

export const returnUnusedAccess = () => ask("returnUnusedAccess");
