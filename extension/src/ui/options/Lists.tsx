import type { Facts } from "../../core/decide";
import type { Saved } from "../../storage/keys";
import { PhoneSection } from "./phone/PhoneSection";
import { RuleList } from "./RuleList";
import { SectionList } from "./SectionList";
import { SettingsSection } from "./SettingsSection";

interface Props {
  saved: Pick<Saved, "laptopRules" | "phone" | "warn">;
  facts: Facts;
  onEdit: (id: string | null) => void;
}

export function Lists({ saved, facts, onEdit }: Props) {
  return (
    <>
      <RuleList facts={facts} onEdit={onEdit} />
      <SectionList laptop={saved.laptopRules} phone={saved.phone?.rules ?? null} />
      <PhoneSection phone={saved.phone} />
      <SettingsSection laptop={saved.laptopRules} phoneDayStart={saved.phone?.rules?.dayStartMinute ?? null} warn={saved.warn} />
    </>
  );
}
