package model;

public enum AppointmentStatus {

    BOOKED {
        @Override
        public boolean canMoveTo(AppointmentStatus next) {
            return next == CHECKED_IN
                    || next == CANCELLED
                    || next == NO_SHOW;
        }
    },

    CHECKED_IN {
        @Override
        public boolean canMoveTo(AppointmentStatus next) {
            return next == IN_PROGRESS
                    || next == CANCELLED
                    || next == NO_SHOW;
        }
    },

    IN_PROGRESS {
        @Override
        public boolean canMoveTo(AppointmentStatus next) {
            return next == COMPLETED;
        }
    },

    COMPLETED {
        @Override
        public boolean canMoveTo(AppointmentStatus next) {
            return false;
        }
    },

    CANCELLED {
        @Override
        public boolean canMoveTo(AppointmentStatus next) {
            return false;
        }
    },

    NO_SHOW {
        @Override
        public boolean canMoveTo(AppointmentStatus next) {
            return false;
        }
    };

    public abstract boolean canMoveTo(AppointmentStatus next);
    
}