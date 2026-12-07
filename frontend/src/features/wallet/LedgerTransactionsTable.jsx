import { useState } from 'react';

import {

  ArrowDownLeft,

  ArrowUpRight,

  ClipboardList,

  Copy,

  Check,

} from 'lucide-react';

import { toast } from 'sonner';

import {

  formatCurrency,

} from '../papertrading/paperTradingUtils';

import {

  formatTradeTime,

} from '../papertrading/paperTradeUtils';


// ==========================================
// ACCOUNT LABELS
// ==========================================

const ACCOUNT_LABELS = {

  AVAILABLE_FUNDS: 'Available Funds',

  LOCKED_FUNDS: 'Locked Funds',

  SYSTEM: 'System',

  PAPER_MARKET_CLEARING: 'Paper Market Clearing',

};


// ==========================================
// TRANSACTION TYPE BADGE
// ==========================================

function EntryTypeBadge({ entryType }) {

  const isCredit = entryType === 'CREDIT';

  const isDebit = entryType === 'DEBIT';


  const style = isCredit

    ? 'bg-emerald-500/10 text-emerald-400'

    : isDebit

      ? 'bg-red-500/10 text-red-400'

      : 'bg-gray-500/10 text-gray-400';


  return (

    <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-medium ${style}`}>

      {isCredit && (

        <ArrowDownLeft size={14} />

      )}

      {isDebit && (

        <ArrowUpRight size={14} />

      )}

      {entryType ?? 'UNKNOWN'}

    </span>

  );
}


// ==========================================
// ACCOUNT TYPE BADGE
// ==========================================

function AccountTypeBadge({ accountType }) {

  const style =

    accountType === 'AVAILABLE_FUNDS'

      ? 'bg-blue-500/10 text-blue-400'

      : accountType === 'LOCKED_FUNDS'

        ? 'bg-amber-500/10 text-amber-400'

        : 'bg-gray-500/10 text-gray-400';


  return (

    <span className={`inline-flex rounded-md px-2.5 py-1 text-xs ${style}`}>

      {ACCOUNT_LABELS[accountType] ??

        accountType ??

        'Unknown'}

    </span>

  );
}


// ==========================================
// TRANSACTION ID
// ==========================================

function TransactionId({ transactionId }) {

  const [copied, setCopied] = useState(false);


  async function handleCopy() {

    try {

      await navigator.clipboard.writeText(

        transactionId

      );

      setCopied(true);

      toast.success('Transaction ID copied');

    } catch {

      toast.error('Unable to copy transaction ID');

    }
  }


  if (!transactionId) {

    return '—';
  }


  return (

    <button

      type="button"

      title={transactionId}

      aria-label={`Copy transaction ID ${transactionId}`}

      onClick={handleCopy}

      className="flex items-center gap-2 font-mono text-xs text-text-secondary hover:text-primary"

    >

      {transactionId.slice(0, 8)}...

      {copied ? (

        <Check

          size={13}

          className="text-emerald-400"

        />

      ) : (

        <Copy size={13} />

      )}

    </button>

  );
}


// ==========================================
// FORMAT SIGNED AMOUNT
// ==========================================

function formatEntryAmount(entry) {

  if (entry.amount == null) {

    return '—';
  }


  const amount = Number(entry.amount);


  if (!Number.isFinite(amount)) {

    return '—';
  }


  if (entry.entryType === 'CREDIT') {

    return `+${formatCurrency(Math.abs(amount))}`;
  }


  if (entry.entryType === 'DEBIT') {

    return `-${formatCurrency(Math.abs(amount))}`;
  }


  return formatCurrency(amount);
}


// ==========================================
// LEDGER TRANSACTIONS TABLE
// ==========================================

export default function LedgerTransactionsTable({

  transactions = [],

  isLoading = false,

}) {

  if (isLoading) {

    return (

      <div className="space-y-3 p-5">

        {Array.from({ length: 6 }, (_, index) => (

          <div

            key={index}

            className="h-14 animate-pulse rounded-lg bg-background"

          />

        ))}

      </div>

    );
  }


  if (transactions.length === 0) {

    return (

      <div className="flex min-h-[280px] flex-col items-center justify-center gap-4 p-6 text-center">

        <div className="rounded-xl bg-primary/10 p-4">

          <ClipboardList

            size={32}

            className="text-primary"

          />

        </div>

        <h3 className="font-semibold">

          No Ledger Entries Found

        </h3>

        <p className="max-w-sm text-sm text-text-secondary">

          Wallet credits, debits, reservations and

          settlements will appear here.

        </p>

      </div>

    );
  }


  return (

    <div className="overflow-x-auto">

      <table className="w-full whitespace-nowrap text-left text-sm">

        <thead className="border-b border-border bg-background text-xs text-text-secondary">

          <tr>

            {[

              'Entry ID',

              'Transaction ID',

              'Description',

              'Account',

              'Entry Type',

              'Amount',

              'Created At (IST)',

            ].map(header => (

              <th

                key={header}

                className="px-4 py-4 font-medium"

              >

                {header}

              </th>

            ))}

          </tr>

        </thead>


        <tbody className="divide-y divide-border">

          {transactions.map(entry => (

            <tr

              key={entry.id}

              className="transition-colors hover:bg-surface-hover"

            >

              {/* Entry ID */}

              <td className="px-4 py-4 text-text-secondary">

                #{entry.id}

              </td>


              {/* Transaction ID */}

              <td className="px-4 py-4">

                <TransactionId

                  transactionId={entry.transactionId}

                />

              </td>


              {/* Description */}

              <td className="px-4 py-4">

                <p className="min-w-[180px] max-w-[320px] whitespace-normal font-medium">

                  {entry.description ?? 'Ledger entry'}

                </p>

              </td>


              {/* Account type */}

              <td className="px-4 py-4">

                <AccountTypeBadge

                  accountType={entry.accountType}

                />

              </td>


              {/* Entry type */}

              <td className="px-4 py-4">

                <EntryTypeBadge

                  entryType={entry.entryType}

                />

              </td>


              {/* Amount */}

              <td className={`px-4 py-4 font-semibold ${

                entry.entryType === 'CREDIT'

                  ? 'text-emerald-400'

                  : entry.entryType === 'DEBIT'

                    ? 'text-red-400'

                    : 'text-text-primary'

              }`}>

                {formatEntryAmount(entry)}

              </td>


              {/* Created at */}

              <td className="px-4 py-4 text-xs text-text-secondary">

                {formatTradeTime(entry.createdAt)}

              </td>

            </tr>

          ))}

        </tbody>

      </table>

    </div>

  );
}