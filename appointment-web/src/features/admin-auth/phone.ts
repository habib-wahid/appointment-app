/**
 * Turns what the owner typed after the fixed "+880" prefix into the phone sent to
 * POST /api/admin/session. Only formatting: spaces and dashes go, and a pasted
 * leading "0", "880" or "+880" is not doubled. The backend validates the number.
 */
export function toLoginPhone(input: string): string {
  let digits = input.replace(/\D/g, "");
  if (digits.startsWith("880")) digits = digits.slice(3);
  if (digits.startsWith("0")) digits = digits.slice(1);
  return digits ? `+880${digits}` : "";
}
