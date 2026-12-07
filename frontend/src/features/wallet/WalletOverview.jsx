import {

  Wallet,

  LockKeyhole,

  IndianRupee,

  ShieldCheck,

  ShieldAlert,

  RefreshCw,

  AlertTriangle,

} from 'lucide-react';

import Card from '../../components/ui/Card';

import {

  formatCurrency,

} from '../papertrading/paperTradingUtils';


// ==========================================
// BALANCE CARD
// ==========================================

function BalanceCard({

  title,

  value,

  icon: Icon,

  description,

  valueClassName = 'text-text-primary',

  isLoading = false,

}) {

  return (

    <Card className="space-y-4 p-5">

      <div className="flex items-center justify-between gap-3">

        <p className="text-sm text-text-secondary">

          {title}

        </p>

        <div className="rounded-lg bg-primary/10 p-3">

          <Icon

            size={21}

            className="text-primary"

          />

        </div>

      </div>


      {isLoading ? (

        <div className="h-9 w-40 animate-pulse rounded-lg bg-background" />

      ) : (

        <p className={`break-words text-3xl font-semibold ${valueClassName}`}>

          {formatCurrency(value)}

        </p>

      )}


      <p className="text-xs text-text-secondary">

        {description}

      </p>

    </Card>

  );
}


// ==========================================
// RECONCILIATION ROW
// ==========================================

function ReconciliationRow({

  label,

  value,

}) {

  return (

    <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border/60 py-3 last:border-0">

      <span className="text-sm text-text-secondary">

        {label}

      </span>

      <span className="font-medium">

        {formatCurrency(value)}

      </span>

    </div>

  );
}


// ==========================================
// WALLET RECONCILIATION
// ==========================================

function ReconciliationCard({

  reconciliation,

  isLoading,

  isFetching,

  isError,

  onRefresh,

}) {

  const reconciled =

    reconciliation?.reconciled === true;


  const hasResult =

    Boolean(reconciliation) && !isError;


  return (

    <Card className="space-y-5 p-5">

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div className="flex items-center gap-3">

          <div className={`rounded-lg p-3 ${

            !hasResult

              ? 'bg-primary/10 text-primary'

              : reconciled

                ? 'bg-emerald-500/10 text-emerald-400'

                : 'bg-red-500/10 text-red-400'

          }`}>

            {!hasResult || reconciled ? (

              <ShieldCheck size={24} />

            ) : (

              <ShieldAlert size={24} />

            )}

          </div>


          <div>

            <h2 className="font-semibold">

              Wallet Reconciliation

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              Verify wallet balances against the financial ledger

            </p>

          </div>

        </div>


        <button

          type="button"

          disabled={isFetching}

          onClick={onRefresh}

          className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs disabled:opacity-50"

        >

          <RefreshCw

            size={15}

            className={

              isFetching

                ? 'animate-spin'

                : ''

            }

          />

          Verify Ledger

        </button>

      </div>


      {isLoading ? (

        <div className="h-40 animate-pulse rounded-lg bg-background" />

      ) : isError || !reconciliation ? (

        <div className="flex items-center gap-3 rounded-lg bg-amber-500/10 p-4 text-sm text-amber-400">

          <AlertTriangle size={20} />

          Wallet reconciliation is currently unavailable.

        </div>

      ) : (

        <>

          <div className={`flex items-center gap-3 rounded-lg p-4 ${

            reconciled

              ? 'bg-emerald-500/10 text-emerald-400'

              : 'bg-red-500/10 text-red-400'

          }`}>

            {reconciled ? (

              <ShieldCheck size={21} />

            ) : (

              <ShieldAlert size={21} />

            )}

            <div>

              <p className="text-sm font-semibold">

                {reconciled

                  ? 'Wallet Successfully Reconciled'

                  : 'Balance Mismatch Detected'}

              </p>

              <p className="mt-1 text-xs">

                {reconciled

                  ? 'Stored wallet balances match calculated ledger balances.'

                  : 'Wallet and ledger balances do not match. Investigation is required.'}

              </p>

            </div>

          </div>


          <div className="grid gap-5 md:grid-cols-2">

            <div className="rounded-lg border border-border bg-background p-4">

              <h3 className="mb-2 text-sm font-semibold">

                Available Funds

              </h3>

              <ReconciliationRow

                label="Wallet Balance"

                value={

                  reconciliation.walletAvailableBalance

                }

              />

              <ReconciliationRow

                label="Ledger Balance"

                value={

                  reconciliation.ledgerAvailableBalance

                }

              />

            </div>


            <div className="rounded-lg border border-border bg-background p-4">

              <h3 className="mb-2 text-sm font-semibold">

                Locked Funds

              </h3>

              <ReconciliationRow

                label="Wallet Balance"

                value={

                  reconciliation.walletLockedBalance

                }

              />

              <ReconciliationRow

                label="Ledger Balance"

                value={

                  reconciliation.ledgerLockedBalance

                }

              />

            </div>

          </div>

        </>

      )}

    </Card>

  );
}


// ==========================================
// WALLET OVERVIEW
// ==========================================

export default function WalletOverview({

  wallet,

  isWalletLoading = false,

  reconciliation,

  isReconciliationLoading = false,

  isReconciliationFetching = false,

  isReconciliationError = false,

  onReconcile,

}) {

  return (

    <div className="space-y-5">

      <div className="grid gap-4 md:grid-cols-3">

        <BalanceCard

          title="Total Wallet Balance"

          value={wallet?.totalBalance}

          icon={Wallet}

          description="Available and reserved  funds"

          isLoading={isWalletLoading}

        />


        <BalanceCard

          title="Available Funds"

          value={wallet?.availableBalance}

          icon={IndianRupee}

          description="Funds available for new purchases"

          valueClassName="text-emerald-400"

          isLoading={isWalletLoading}

        />


        <BalanceCard

          title="Locked Funds"

          value={wallet?.lockedBalance}

          icon={LockKeyhole}

          description="Funds reserved for open orders"

          valueClassName="text-amber-400"

          isLoading={isWalletLoading}

        />

      </div>


      <ReconciliationCard

        reconciliation={reconciliation}

        isLoading={isReconciliationLoading}

        isFetching={isReconciliationFetching}

        isError={isReconciliationError}

        onRefresh={onReconcile}

      />

    </div>

  );
}