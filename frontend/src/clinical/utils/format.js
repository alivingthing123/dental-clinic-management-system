export function formatMoney(value) {
  return Number(value).toLocaleString('en-US', { maximumFractionDigits: 2 });
}
