import {
  useEffect,
  useRef,
  useState,
} from 'react';

import { Bell } from 'lucide-react';

import {
  useAppSelector,
} from '../../hooks/useAppSelector';

import {
  selectUnreadNotificationCount,
} from './notificationSlice';

import {
  formatUnreadCount,
} from './notificationUtils';

import NotificationDropdown from './NotificationDropdown';


// ==========================================
// NOTIFICATION BELL
// ==========================================

export default function NotificationBell() {

  const [isOpen, setIsOpen] = useState(false);

  const containerRef = useRef(null);

  const buttonRef = useRef(null);


  const unreadCount = useAppSelector(
    selectUnreadNotificationCount
  );


  // ==========================================
  // CLOSE ON OUTSIDE CLICK OR ESCAPE
  // ==========================================

  useEffect(() => {

    if (!isOpen) {
      return;
    }


    function handleOutsideClick(event) {

      if (
        containerRef.current &&
        !containerRef.current.contains(event.target)
      ) {

        setIsOpen(false);

      }

    }


    function handleKeyDown(event) {

      if (event.key === 'Escape') {

        setIsOpen(false);

        buttonRef.current?.focus();

      }

    }


    document.addEventListener(
      'pointerdown',
      handleOutsideClick
    );

    document.addEventListener(
      'keydown',
      handleKeyDown
    );


    return () => {

      document.removeEventListener(
        'pointerdown',
        handleOutsideClick
      );

      document.removeEventListener(
        'keydown',
        handleKeyDown
      );

    };

  }, [isOpen]);


  function closeDropdown() {

    setIsOpen(false);

    buttonRef.current?.focus();

  }


  return (

    <div
      ref={containerRef}
      className="relative"
    >

      <button

        ref={buttonRef}

        type="button"

        title="Notifications"

        aria-label={`Notifications, ${unreadCount} unread`}

        aria-expanded={isOpen}

        aria-controls={
          isOpen
            ? 'notification-dropdown'
            : undefined
        }

        onClick={() =>
          setIsOpen(previous => !previous)
        }

        className={`relative flex h-10 w-10 items-center justify-center rounded-lg transition-colors ${
          isOpen
            ? 'bg-primary/10 text-primary'
            : 'text-text-secondary hover:bg-background hover:text-primary'
        }`}

      >

        <Bell size={20} />


        {unreadCount > 0 && (

          <span className="absolute -right-1 -top-1 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-semibold text-white">

            {formatUnreadCount(unreadCount)}

          </span>

        )}

      </button>


      {isOpen && (

        <NotificationDropdown
          onClose={closeDropdown}
        />

      )}

    </div>

  );

}