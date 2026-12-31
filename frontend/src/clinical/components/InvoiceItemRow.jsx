import { formatMoney } from '../utils/format';

export default function InvoiceItemRow({
  item,
  index,
  medicines,
  treatments,
  canRemove,
  onChange,
  onSelect,
  onRemove,
}) {
  const usesCatalog = item.itemType !== 'OTHER';
  const catalog = item.itemType === 'MEDICINE' ? medicines : treatments;

  return (
    <div className="row g-2 mb-3 align-items-end invoice-line">
      <div className="col-md-3">
        <label className="form-label" htmlFor={`invoice-item-${index}-type`}>
          Type
        </label>
        <select
          id={`invoice-item-${index}-type`}
          aria-label={`Item ${index + 1} type`}
          className="form-select"
          value={item.itemType}
          onChange={(event) => onChange(index, 'itemType', event.target.value)}
        >
          <option value="TREATMENT">Treatment</option>
          <option value="MEDICINE">Medicine</option>
          <option value="OTHER">Other</option>
        </select>
      </div>
      <div className="col-md-3">
        <label className="form-label" htmlFor={`invoice-item-${index}-name`}>
          Item name
        </label>
        {usesCatalog ? (
          <select
            id={`invoice-item-${index}-name`}
            aria-label={`Choose catalog item ${index + 1}`}
            className="form-select"
            required
            value={item.catalogId}
            onChange={(event) => onSelect(index, item.itemType, event.target.value)}
          >
            <option value="">Choose saved item</option>
            {catalog?.map((option) => (
              <option key={option.id} value={option.id}>
                {item.itemType === 'MEDICINE'
                  ? option.medicineName
                  : option.treatmentName}
                {option.price == null
                  ? ' (price not set)'
                  : ` — ${formatMoney(option.price)} MMK`}
              </option>
            ))}
          </select>
        ) : (
          <input
            id={`invoice-item-${index}-name`}
            aria-label={`Item ${index + 1} description`}
            className="form-control"
            required
            maxLength={255}
            value={item.itemName}
            onChange={(event) => onChange(index, 'itemName', event.target.value)}
          />
        )}
      </div>
      <div className="col-md-2">
        <label className="form-label" htmlFor={`invoice-item-${index}-quantity`}>
          Quantity
        </label>
        <input
          id={`invoice-item-${index}-quantity`}
          aria-label={`Item ${index + 1} quantity`}
          className="form-control"
          type="number"
          min="1"
          max="10000"
          required
          value={item.quantity}
          onChange={(event) => onChange(index, 'quantity', event.target.value)}
        />
      </div>
      <div className="col-md-3">
        <label className="form-label" htmlFor={`invoice-item-${index}-price`}>
          Unit price
        </label>
        <input
          id={`invoice-item-${index}-price`}
          aria-label={`Item ${index + 1} price`}
          className="form-control"
          type="number"
          min="0"
          max="99999999.99"
          step="0.01"
          required
          readOnly={usesCatalog}
          value={item.unitPrice}
          onChange={(event) => onChange(index, 'unitPrice', event.target.value)}
        />
      </div>
      <div className="col-md-1">
        <button
          type="button"
          className="btn btn-outline-danger"
          aria-label={`Remove item ${index + 1}`}
          disabled={!canRemove}
          onClick={() => onRemove(index)}
        >
          ×
        </button>
      </div>
    </div>
  );
}
