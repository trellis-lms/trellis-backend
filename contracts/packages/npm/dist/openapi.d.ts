export interface paths {
    "/api/admin/feedback": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listFeedback"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/feedback/{id}/state": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeFeedbackState"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/mail-settings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMailSettings"];
        put: operations["saveMailSettings"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/mail-settings/test": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["testMailSettings"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/settings/auth-methods": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getAuthMethods"];
        put: operations["updateAuthMethods"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get"];
        put?: never;
        post?: never;
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch: operations["update"];
        trace?: never;
    };
    "/api/admin/users/{id}/password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["setPassword"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users/{id}/restore": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["restore"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users/{id}/sessions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["sessions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users/{id}/sessions/{sessionId}/revoke": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["revokeSession"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users/{id}/sessions/revoke": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["revokeSessions"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/users/{id}/suspend": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["suspend"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/videos/{videoId}/groups": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["chooseVideoGroups"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/videos/{videoId}/sort": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["resortVideo"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/videos/{videoId}/visibility": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["setVideoVisibility"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/videos/hidden": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listHiddenVideos"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/videos/review": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listVideosToReview"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/admin/videos/sorting": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listVideoSorting"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/app-config": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["appConfig"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/forgot-password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["forgotPassword"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/login": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["login"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/logout": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["logout"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["me"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/oauth/authorization": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["oauthAuthorization"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/oauth/link": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["oauthLink"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/oauth/sign-in": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["oauthSignIn"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/refresh": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["refresh"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/register": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["register"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/resend-verification": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["resendVerification"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/reset-password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["resetPassword"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/temporary-password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["temporaryPassword"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/verify-email": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["verifyEmail"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/class-invites/accept": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["acceptInvite"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/class-posts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["createClassPosts"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/class-posts/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getClassPost"];
        put: operations["editClassPost"];
        post?: never;
        delete: operations["deleteClassPost"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/class-posts/{id}/pin": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["pinClassPost"];
        post?: never;
        delete: operations["unpinClassPost"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/class-posts/{id}/publication": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["publishClassPost"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listClasses"];
        put?: never;
        post: operations["createClass"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getTeachingClass"];
        put: operations["editClass"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/archive": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["archiveClass"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/invites": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listInvites"];
        put?: never;
        post: operations["createInvite"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/invites/{inviteId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["revokeInvite"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMembers"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/members/{studentId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["removeMember"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/posts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listClassPosts"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/classes/{id}/restore": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["restoreClass"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/courses": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listCourses"];
        put?: never;
        post: operations["createCourse"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/courses/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getCourse"];
        put: operations["updateCourse"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/courses/{code}/activate": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["activateCourse"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/courses/{code}/archive": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["archiveCourse"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-attempts/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getExamAttempt"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-attempts/{id}/device-recovery": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["recoverExamAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-attempts/{id}/grades": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listExamAttemptGrades"];
        put?: never;
        post: operations["gradeExamAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-devices/events": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listExamDeviceEvents"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-devices/locks": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listExamDeviceLocks"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listExamRounds"];
        put?: never;
        post: operations["createExamRound"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getExamRound"];
        put: operations["updateExamRound"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/archive": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["archiveExamRound"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/cancel": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["cancelExamRound"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/close": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["closeExamRound"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/guests/{guestId}/alias": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["setExamRoundGuestAlias"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/guests/{guestId}/details": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["removeExamRoundGuestDetails"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/link": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getExamRoundLink"];
        put: operations["switchExamRoundLink"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/link/replacement": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["replaceExamRoundLink"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/open": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["openExamRound"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/participants": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listExamRoundParticipants"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/participants/{studentId}/alias": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["setExamRoundAlias"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/participants/counts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["countExamRoundParticipants"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/participants/invalidate": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["invalidateExamRoundParticipants"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/participants/restore": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["restoreExamRoundParticipants"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/participants/restrict": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["restrictExamRoundParticipants"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/releases": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["releaseExamRoundResults"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/exam-rounds/{id}/reminders": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["sendExamRoundReminder"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/feedback": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["sendFeedback"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/gradebook": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listGradebook"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/gradebook/exports": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["exportGradebook"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/gradebook/figures": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getGradebookFigures"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getGuestExamLink"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["startGuestAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts/{attemptId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getGuestAttempt"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts/{attemptId}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveGuestAnswers"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts/{attemptId}/hand-in": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["handInGuestAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts/{attemptId}/leaves": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["recordGuestLeaves"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts/{attemptId}/pictures/{mediaId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getGuestPicture"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/attempts/{attemptId}/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getGuestAttemptResult"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guest/exam-links/{code}/guests": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["createGuest"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/home/learner": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getLearnerHome"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/home/teacher": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getTeacherHome"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/learn/courses/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getCourse_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/live-challenges": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listLiveChallenges"];
        put?: never;
        post: operations["createLiveChallenge"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/live-challenges/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getLiveChallenge"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/live-challenges/{id}/tickets": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["issueLiveChallengeTicket"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/assignments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyAssignments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/assignments/{roundId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyExamAssignment"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/assignments/{roundId}/attempts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["startMyAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/assignments/counts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["countMyAssignments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/attempts/{attemptId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyAttempt"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/attempts/{attemptId}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveMyAnswers"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/attempts/{attemptId}/hand-in": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["handInMyAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/attempts/{attemptId}/leaves": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["recordMyLeaves"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/attempts/{attemptId}/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyAttemptResult"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/capabilities": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyCapabilities"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/class-posts/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyClassPost"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/classes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyClasses"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/classes/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyClass"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/classes/{id}/classmates": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyClassmates"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/classes/{id}/posts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyClassPosts"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/exam-links/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyExamLink"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/exam-links/{code}/attempts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["startMyLinkAttempt"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/guides": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyGuides"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/guides/{role}/{key}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["setMyGuide"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/guides/import": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["importMyHiddenGuides"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/live-challenges": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyLiveChallenges"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/live-challenges/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyLiveChallenge"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/mistakes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMistakes"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/mistakes/{id}/retries": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["retryMistake"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/mistakes/origins": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMistakeOrigins"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/mistakes/practice": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMistakePractice"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/mistakes/summary": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMistakeSummary"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listPracticeSets"];
        put?: never;
        post: operations["createPracticeSet"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getPracticeSet"];
        put: operations["updatePracticeSet"];
        post?: never;
        delete: operations["deletePracticeSet"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/mock-exams": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMockExams"];
        put?: never;
        post: operations["startMockExam"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/mock-exams/{examId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMockExam"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/mock-exams/{examId}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveMockAnswers"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/mock-exams/{examId}/submit": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["submitMockExam"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/progress": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getPracticeProgress"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/questions/{questionId}/check": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["checkPracticeAnswer"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/{id}/runs": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["recordPracticeRun"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/practice-sets/summary": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getPracticeSummary"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/question-sets/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["readQuestionSet"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/results": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listMyResults"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/results/counts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["countMyResults"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/review-games": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewGames"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/review-games/{roundId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getReviewGame"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/review-games/{roundId}/questions/{questionId}/check": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["checkReviewGameAnswer"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/review-games/{roundId}/runs": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["saveReviewGameRun"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/shared-question-sets": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listSharedQuestionSets"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/teaching": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyTeaching"];
        put?: never;
        post: operations["startTeaching"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/video-assignments/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMyVideoAssignment"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/video-assignments/{id}/sentences/{cueIndex}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["answerLessonSentence"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/video-assignments/{id}/sentences/{cueIndex}/watched": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["watchLessonSentence"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/me/video-assignments/{id}/words/{wordId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveLessonWord"];
        post?: never;
        delete: operations["removeLessonWord"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/media/{id}/url": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMediaUrl"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/media/uploads": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["requestMediaUpload"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/media/uploads/{id}/complete": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["completeMediaUpload"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notification-inbox/items": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listInboxItems"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notification-inbox/items/{itemId}/read": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["markInboxItemRead"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notification-inbox/read-until": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["markInboxReadUntil"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notification-inbox/stream": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["streamInbox"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notification-inbox/unread-count": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getUnreadCount"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listNotifications"];
        put?: never;
        post: operations["createNotification"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notifications/{code}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getNotification"];
        put: operations["updateNotification"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notifications/{code}/archive": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["archiveNotification"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notifications/{code}/publish": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["publishNotification"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notifications/{code}/stats": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getNotificationStats"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/ops/events/{eventType}/dlq/replay": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["replay"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/ops/read-models": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["readModels"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/ops/read-models/{name}/rebuild": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["rebuild"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/permissions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listPermissions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/audit-events": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["search"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/audit-events/export": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["export"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/audit-settings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getAuditSettings"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/maintenance": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMaintenance"];
        put: operations["updateMaintenance"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/role-grants": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["list"];
        put?: never;
        post: operations["grant"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/role-grants/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["revoke"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/security-events": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["searchSecurityEvents"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/seo": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getSeo"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/platform/seo/settings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getSeoSettings"];
        put: operations["updateSeoSettings"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/previews": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["start"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/previews/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["get_1"];
        put?: never;
        post?: never;
        delete: operations["end"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-banks": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listQuestionBanks"];
        put?: never;
        post: operations["createQuestionBank"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-banks/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["renameQuestionBank"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-banks/{id}/archive": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["archiveQuestionBank"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listQuestionSets"];
        put?: never;
        post: operations["createQuestionSet"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getQuestionSet"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}/content": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveQuestionSet"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}/question-copies": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["copyQuestions"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}/revisions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listQuestionSetRevisions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}/revisions/{number}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getQuestionSetRevision"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}/shares": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listQuestionSetShares"];
        put?: never;
        post: operations["shareQuestionSet"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/question-sets/{id}/shares/{shareId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["revokeQuestionSetShare"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/questions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listQuestions"];
        put?: never;
        post: operations["createQuestion"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/questions/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getQuestion"];
        put: operations["updateQuestion"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/questions/{id}/revisions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listQuestionRevisions"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["answerReviewCard"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/answers/{clientReviewId}/undo": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["undoReviewAnswer"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewCards"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/{cardId}/sources/{sourceId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["removeWordSource"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getReviewCard"];
        put: operations["updateReviewCard"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/{id}/check": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["checkReviewCardAnswer"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/{id}/topic-result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordWordTopic"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/actions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["applyCardAction"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/topic": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["setCardTopic"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/cards/totals": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["reviewCardTotals"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/days": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewDays"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/days/{date}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewDayAnswers"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/days/{date}/due": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewDayDueCards"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/decks": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewDecks"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/forecast": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["reviewForecast"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/progress": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getReviewProgress"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/queue": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["reviewQueue"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/sentences": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["saveSentence"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/sentences/{cardId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete: operations["removeSentence"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/settings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getReviewSettings"];
        put: operations["updateReviewSettings"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/topics": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listReviewTopics"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/videos/{videoId}/saved": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["savedInVideo"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/review/words": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["saveWord"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getTranslationProviders"];
        put: operations["saveTranslationProviders"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/{provider}/key": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveTranslationKey"];
        post?: never;
        delete: operations["removeTranslationKey"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/{provider}/preview": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["previewTranslation"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/{provider}/test": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["testTranslationProvider"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/answering-keys": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["reportTranslationKeyAnswered"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/changes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listTranslationProviderChanges"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/character-releases": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["releaseTranslationCharacters"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/character-reservations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["reserveTranslationCharacters"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/character-settlements": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["settleTranslationCharacters"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/limited-keys": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["reportTranslationKeyLimited"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/rejected-keys": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["reportTranslationKeyRefused"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/token-usage": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["reportTranslationTokens"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/translation-providers/worker": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["readTranslationProviderKeys"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listClassVideoAssignments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getVideoAssignment"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/{id}/cancel": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["cancelVideoAssignment"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/{id}/due-date": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["changeVideoAssignmentDueDate"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/{id}/reminders": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["remindVideoAssignment"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/{id}/students": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listAssignmentStudents"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/{id}/students/{studentId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getAssignmentStudent"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-assignments/card-figures": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getClassCardFigures"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getCaptionSources"];
        put: operations["saveCaptionPolicy"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/{source}/reservations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["reserveCaptionCall"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/changes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listCaptionChanges"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/policy": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getCaptionPolicy"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/provider-keys": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["readProviderKeys"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/providers/{provider}/key": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveProviderKey"];
        post?: never;
        delete: operations["removeProviderKey"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/reservations/{key}/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["settleCaptionCall"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/status": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["reportCaptionStatus"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-caption-sources/usage": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getCaptionUsage"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listVideoLessons"];
        put?: never;
        post: operations["createVideoLesson"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getVideoLesson"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons/{id}/assignments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listLessonAssignments"];
        put?: never;
        post: operations["assignVideoLesson"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons/{id}/draft": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["saveVideoLessonDraft"];
        post?: never;
        delete: operations["discardVideoLessonDraft"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons/{id}/embedding": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordVideoLessonEmbedding"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons/{id}/revisions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["saveVideoLesson"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-lessons/totals": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getVideoLessonTotals"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-practice/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["recordAnswer"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getMe"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/import": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["importLibrary"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/notes/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["updateNote"];
        post?: never;
        delete: operations["deleteNote"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/practice": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listHistory"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/settings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["updateSettings"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/videos": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listVideos"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/videos/{videoId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getVideo"];
        put: operations["openVideo"];
        post?: never;
        delete: operations["removeVideo"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/videos/{videoId}/notes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listNotes"];
        put?: never;
        post: operations["addNote"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/videos/{videoId}/position": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordPosition"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-study/me/videos/{videoId}/practice/latest": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listLatest"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["requestTranscript"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getTranscript"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/readings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getReadings"];
        put?: never;
        post: operations["requestReadings"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/readings/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordReadingResult"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordResult"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/translation-requests": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["requestTranslation"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/translation-requests/{language}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getTranslationRequest"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/translation-requests/{language}/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordTranslationResult"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-transcripts/{id}/translations/{language}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["getTranslation"];
        put: operations["saveTranslation"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/video-word-meanings": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post: operations["lookUp"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/videos/public": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listPublicVideos"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/videos/public/{videoId}/availability": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordVideoAvailability"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/videos/public/{videoId}/availability/deferral": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["deferVideoAvailability"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/videos/public/{videoId}/groups": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordVideoGroups"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/videos/public/{videoId}/sort-failure": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put: operations["recordVideoSortFailure"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/videos/public/sections": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get: operations["listPublicVideoSections"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        ActionTokenRequest: {
            token: string;
        };
        AdminAuthMethodSettingsView: {
            authMethods: components["schemas"]["AuthMethodsView"];
            googleConfigured: boolean;
            history: components["schemas"]["AuthMethodSettingHistoryView"][];
            /** Format: int64 */
            revision: number;
            selfTeaching: boolean;
            /** Format: date-time */
            updatedAt: string;
            updatedBy: string;
        };
        AdminFeedbackPage: {
            hasNext: boolean;
            items: components["schemas"]["AdminFeedbackView"][];
            nextCursor?: string;
        };
        AdminFeedbackView: {
            /** Format: date-time */
            createdAt: string;
            id: string;
            /** @enum {string} */
            kind: "PROBLEM" | "IDEA" | "OTHER";
            message: string;
            pagePath?: string;
            sender: components["schemas"]["FeedbackSenderView"];
            /** @enum {string} */
            state: "NEW" | "SEEN" | "DONE";
            uiLanguage: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
        };
        AdminUserDetailView: {
            /** Format: int64 */
            activeSessionCount: number;
            /** Format: date-time */
            createdAt: string;
            displayName: string;
            email?: string;
            emailManagedExternally: boolean;
            /** Format: date-time */
            emailVerifiedAt?: string;
            emergencyAccount: boolean;
            globalRoles: string[];
            id: string;
            /** Format: date-time */
            lastSignInAt?: string;
            /** @enum {string} */
            protection?: "SERVICE" | "RECOVERY" | "DELETED" | "LAST_ADMIN";
            /** @enum {string} */
            status: "PENDING_VERIFICATION" | "ACTIVE" | "DISABLED";
            /** @enum {string} */
            type: "USER" | "SERVICE";
            /** Format: date-time */
            updatedAt: string;
        };
        AdminUserPage: {
            hasNext: boolean;
            items: components["schemas"]["AdminUserView"][];
            nextCursor?: string;
        };
        AdminUserSessionPage: {
            hasNext: boolean;
            items: components["schemas"]["AdminUserSessionView"][];
            nextCursor?: string;
        };
        AdminUserSessionView: {
            active: boolean;
            clientIp?: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            endedAt?: string;
            /** @enum {string} */
            endReason?: "LOGOUT" | "REPLACED" | "PASSWORD_RESET" | "REPLAY" | "ADMIN_REVOKED" | "ACCOUNT_DISABLED" | "EXPIRED";
            id: string;
            userAgent?: string;
        };
        AdminUserView: {
            /** Format: date-time */
            createdAt: string;
            displayName: string;
            email?: string;
            /** Format: date-time */
            emailVerifiedAt?: string;
            id: string;
            /** @enum {string} */
            protection?: "SERVICE" | "RECOVERY" | "DELETED" | "LAST_ADMIN";
            /** @enum {string} */
            status: "PENDING_VERIFICATION" | "ACTIVE" | "DISABLED";
            /** @enum {string} */
            type: "USER" | "SERVICE";
        };
        Answer: {
            choiceIds?: string[];
            questionId: string;
            statementId?: string;
            typed?: string;
        };
        AnswerKey: {
            acceptedAnswers?: string[];
            correct?: boolean;
            correctOptionIds?: string[];
            order?: string[];
            pairs?: components["schemas"]["PairMatch"][];
            statementAnswers?: components["schemas"]["StatementAnswer"][];
        };
        AnswerLessonSentenceRequest: {
            clientAnswerId: string;
            /** @enum {string} */
            kind: "FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            /** @enum {string} */
            selfRating?: "HARD" | "OK" | "GOOD";
            typed?: string;
        };
        AnswerRequest: {
            /** Format: int64 */
            baseVersion?: number;
            questionRevisionId?: string;
            response?: components["schemas"]["AnswerResponse"];
        };
        AnswerResponse: {
            optionIds?: string[];
            orderedIds?: string[];
            pairs?: components["schemas"]["PairChoice"][];
            statementAnswers?: components["schemas"]["StatementValue"][];
            text?: string;
            value?: boolean;
        };
        AnswerResultsView: {
            /** Format: date-time */
            deadlineAt?: string;
            items: components["schemas"]["AnswerResultView"][];
            /** Format: date-time */
            serverNow: string;
        };
        AnswerResultView: {
            questionRevisionId: string;
            response?: components["schemas"]["AnswerResponse"];
            /** Format: date-time */
            savedAt?: string;
            stale?: boolean;
            /** Format: int64 */
            version?: number;
        };
        AnswerReviewCardRequest: {
            cardId: string;
            clientReviewId: string;
            /** Format: int32 */
            durationMs?: number;
            /** Format: int64 */
            expectedVersion: number;
            /** @enum {string} */
            rating: "AGAIN" | "HARD" | "GOOD" | "EASY";
        };
        AnswerView: {
            clientReviewId: string;
            /** Format: date-time */
            dueAfter: string;
            /** @enum {string} */
            rating: "AGAIN" | "HARD" | "GOOD" | "EASY";
            /** Format: date-time */
            reviewedAt: string;
            /** Format: int32 */
            scheduledDays: number;
        };
        AppConfig: {
            authMethods: components["schemas"]["AuthMethods"];
            featureFlags: components["schemas"]["ClientFeatureFlags"];
            mailAvailable: boolean;
            translation: components["schemas"]["TranslationRouting"];
        };
        ApplyCardActionRequest: {
            /** @enum {string} */
            action: "SUSPEND" | "RESUME" | "BURY" | "RESET" | "DELETE";
            cardIds: string[];
        };
        AssignmentClassView: {
            archived: boolean;
            id: string;
            name: string;
        };
        AssignmentCounts: {
            /** Format: int64 */
            again: number;
            /** Format: int64 */
            done: number;
            /** Format: int64 */
            toDo: number;
            /** Format: int64 */
            upcoming: number;
        };
        AssignmentItem: {
            /** Format: int32 */
            attemptsUsed?: number;
            canStart?: boolean;
            classId?: string;
            className?: string;
            /** Format: date-time */
            closedAt?: string;
            /** Format: date-time */
            closesAt?: string;
            /** Format: date-time */
            dueAt?: string;
            id: string;
            /** @enum {string} */
            kind: "EXAM" | "VIDEO";
            /** Format: date-time */
            lastHandedInAt?: string;
            lastHandedInAttemptId?: string;
            /** @enum {string} */
            lastHandInKind?: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
            late?: boolean;
            maxScore?: number;
            name: string;
            /** Format: date-time */
            opensAt?: string;
            /** Format: date-time */
            publishedAt?: string;
            restricted?: boolean;
            resultAttemptId?: string;
            /** @enum {string} */
            resultStatus?: "WAITING" | "RELEASED";
            runningAttemptId?: string;
            score?: number;
            /** @enum {string} */
            status: "UPCOMING" | "TO_DO" | "IN_PROGRESS" | "HANDED_IN" | "MISSED";
            title: string;
        };
        AssignmentPage: {
            hasNext?: boolean;
            items: components["schemas"]["AssignmentItem"][];
            nextCursor?: string;
        };
        AssignmentReminderView: {
            /** Format: int32 */
            recipientCount: number;
            /** Format: date-time */
            sentAt: string;
            text: string;
        };
        AssignmentStudentPage: {
            hasNext?: boolean;
            items: components["schemas"]["RosterStudentView"][];
            nextCursor?: string;
        };
        AssignmentStudentView: {
            /** Format: int32 */
            savedWordCount: number;
            sentences: components["schemas"]["SentenceProgressView"][];
            student: components["schemas"]["RosterStudentView"];
        };
        AssignVideoLessonRequest: {
            classIds: string[];
            /** Format: date-time */
            dueAt: string;
            /** Format: date-time */
            opensAt: string;
            quizRoundId?: string;
            steps: ("WATCH" | "SHADOW" | "DICTATION")[];
        };
        AttemptQuestionView: {
            content: components["schemas"]["QuestionContent"];
            points: number;
            prompt: string;
            questionRevisionId: string;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        AttemptReceiptView: {
            /** Format: int32 */
            answeredCount?: number;
            attemptId: string;
            /** Format: date-time */
            handedInAt: string;
            /** @enum {string} */
            kind: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
        };
        AttemptResultView: {
            /** Format: int32 */
            answeredCount?: number;
            attemptId: string;
            /** Format: date-time */
            handedInAt: string;
            /** @enum {string} */
            handInKind: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
            late?: boolean;
            maxScore?: number;
            name: string;
            /** Format: int32 */
            number?: number;
            roundId: string;
            score?: number;
            sections?: components["schemas"]["ResultSectionView"][];
            /** @enum {string} */
            status: "WAITING" | "RELEASED";
            title: string;
        };
        AttemptSectionView: {
            questions: components["schemas"]["AttemptQuestionView"][];
            title: string;
        };
        AttemptView: {
            answers: components["schemas"]["SavedAnswerView"][];
            /** Format: date-time */
            deadlineAt?: string;
            /** Format: date-time */
            handedInAt?: string;
            /** @enum {string} */
            handInKind?: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
            id: string;
            /** Format: int32 */
            leaveCount?: number;
            /** Format: int32 */
            leaveLimit?: number;
            /** Format: int32 */
            number?: number;
            requireFullScreen?: boolean;
            roundId: string;
            sections: components["schemas"]["AttemptSectionView"][];
            /** Format: date-time */
            serverNow: string;
            /** Format: date-time */
            startedAt: string;
            /** @enum {string} */
            state: "RUNNING" | "HANDED_IN";
        };
        AuditEventPage: {
            hasNext: boolean;
            items: components["schemas"]["AuditEventView"][];
            nextCursor?: string;
        };
        AuditEventView: {
            action: string;
            actorId: string;
            actorType: string;
            aggregateId?: string;
            aggregateType: string;
            correlationId: string;
            eventId: string;
            /** Format: int64 */
            id: number;
            /** Format: date-time */
            occurredAt: string;
            traceId?: string;
        };
        AuditSettingsView: {
            purgeEnabled: boolean;
            retention?: string;
        };
        AuthenticatedUser: {
            displayName: string;
            email: string;
            id: string;
            permissions: string[];
        };
        AuthMethods: {
            google: boolean;
            password: boolean;
        };
        AuthMethodSettingHistoryView: {
            /** Format: date-time */
            changedAt: string;
            changedBy: string;
            changedByName?: string;
            google: boolean;
            password: boolean;
            reason: string;
            /** Format: int64 */
            revision: number;
            selfTeaching: boolean;
        };
        AuthMethodsView: {
            google: boolean;
            password: boolean;
        };
        AuthorizationRedirect: {
            authorizationUrl: string;
        };
        AuthTokens: {
            accessToken: string;
            previousSessionReplaced?: boolean;
            refreshToken: string;
        };
        AvailabilityRequest: {
            ageRestricted?: boolean;
            embeddable?: boolean;
            /** @enum {string} */
            privacy?: "PUBLIC" | "UNLISTED" | "PRIVATE";
        };
        BlankView: {
            accentSlip: boolean;
            correct: boolean;
            expected: string;
            /** Format: int32 */
            position: number;
        };
        CaptionChangePage: {
            hasNext: boolean;
            items: components["schemas"]["CaptionChangeSetView"][];
            nextCursor?: string;
        };
        CaptionChangeSetView: {
            /** Format: date-time */
            at: string;
            author?: string;
            changes: components["schemas"]["CaptionChangeView"][];
            id: string;
        };
        CaptionChangeView: {
            /** @enum {string} */
            kind: "ENABLED" | "DISABLED" | "MOVED" | "LIMITED" | "KEY_SAVED" | "KEY_REMOVED" | "REQUEST_LIMIT";
            /** @enum {string} */
            provider?: "APIFY" | "SUPADATA";
            /** @enum {string} */
            source?: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
        };
        CaptionPeriodTotalsView: {
            /** Format: int32 */
            calls: number;
            /** Format: int64 */
            costMicros: number;
            /** Format: int32 */
            successes: number;
        };
        CaptionPolicyView: {
            /** Format: date-time */
            changedAt: string;
            sources: components["schemas"]["CaptionSourceView"][];
            /** Format: int64 */
            version: number;
        };
        CaptionProviderKeyView: {
            lastFour?: string;
            /** @enum {string} */
            provider: "APIFY" | "SUPADATA";
            rejected: boolean;
            /** Format: date-time */
            savedAt?: string;
            savedBy?: string;
        };
        CaptionProviderUsageView: {
            days: components["schemas"]["CaptionUsageDayView"][];
            /** @enum {string} */
            provider: "APIFY" | "SUPADATA";
        };
        CaptionReservationView: {
            granted: boolean;
            /** @enum {string} */
            refusal?: "DISABLED" | "CALL_CAP" | "COST_CAP";
        };
        CaptionRestItem: {
            /** Format: int64 */
            keyRevision?: number;
            /** @enum {string} */
            source: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
            /** Format: date-time */
            until: string;
        };
        CaptionSourceActivityView: {
            /** Format: int32 */
            calls: number;
            /** Format: int64 */
            costMicros: number;
            /** Format: int32 */
            settled: number;
            /** @enum {string} */
            source: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
            /** Format: int32 */
            successes: number;
        };
        CaptionSourceItem: {
            /** Format: int32 */
            dailyCallCap?: number;
            /** Format: int64 */
            dailyCostCapMicros?: number;
            enabled: boolean;
            /** @enum {string} */
            source: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
        };
        CaptionSourcePeriodsView: {
            last7Days: components["schemas"]["CaptionPeriodTotalsView"];
            last30Days: components["schemas"]["CaptionPeriodTotalsView"];
            /** @enum {string} */
            source: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
        };
        CaptionSourcesView: {
            /** Format: int32 */
            dailyRequestsPerUser: number;
            keys: components["schemas"]["CaptionProviderKeyView"][];
            periods: components["schemas"]["CaptionSourcePeriodsView"][];
            sources: components["schemas"]["CaptionSourceView"][];
            today: components["schemas"]["CaptionSourceActivityView"][];
            /** Format: date-time */
            todayResetsAt: string;
            /** Format: int64 */
            version: number;
        };
        CaptionSourceView: {
            available: boolean;
            /** Format: int32 */
            dailyCallCap?: number;
            /** Format: int64 */
            dailyCostCapMicros?: number;
            enabled: boolean;
            /** Format: date-time */
            restingUntil?: string;
            /** @enum {string} */
            source: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
        };
        CaptionUsageDayView: {
            /** Format: int32 */
            calls: number;
            /** Format: int64 */
            costMicros: number;
            /** Format: date */
            day: string;
            /** Format: int32 */
            settled: number;
            /** Format: int32 */
            successes: number;
        };
        CardsChangedView: {
            /** Format: int32 */
            changed: number;
        };
        CardSentenceView: {
            /** Format: int64 */
            endMs: number;
            readingPieces: components["schemas"]["ReadingPieceView"][];
            spokenInVideo: boolean;
            /** Format: int64 */
            startMs: number;
            transcriptId?: string;
            videoId: string;
            videoTitle: string;
        };
        CardSourceView: {
            /** Format: date-time */
            createdAt: string;
            /** Format: int64 */
            endMs: number;
            id: string;
            sentence: string;
            /** Format: int64 */
            startMs: number;
            transcriptId?: string;
            videoId: string;
        };
        ChangeFeedbackStateRequest: {
            /** @enum {string} */
            state: "NEW" | "SEEN" | "DONE";
        };
        ChangeVideoAssignmentDueRequest: {
            /** Format: date-time */
            dueAt: string;
        };
        CheckReviewCardAnswerRequest: {
            typed: string;
        };
        ChooseVideoGroupsRequest: {
            /** @enum {string} */
            kind?: "TALK" | "INTERVIEW" | "NEWS" | "VLOG" | "LESSON" | "STORY" | "SONG";
            topic?: components["schemas"]["PublicVideoTopic"];
        };
        ClassCardFiguresView: {
            /** Format: int32 */
            activeStudents?: number;
            /** Format: int32 */
            cardsDue?: number;
            groupTooSmall: boolean;
            /** Format: int32 */
            minimumStudents: number;
            /** @enum {string} */
            retention?: "LOW" | "FAIR" | "GOOD";
            /** Format: int32 */
            students?: number;
        };
        ClassInvitePage: {
            hasNext?: boolean;
            items: components["schemas"]["ClassInviteView"][];
            nextCursor?: string;
        };
        ClassInviteView: {
            /** Format: date-time */
            acceptedAt?: string;
            acceptedByName?: string;
            code: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            expiresAt: string;
            id: string;
            /** Format: date-time */
            revokedAt?: string;
            /** @enum {string} */
            status: "PENDING" | "ACCEPTED" | "REVOKED" | "EXPIRED";
        };
        ClassListItemView: {
            archived?: boolean;
            /** Format: date-time */
            archivedAt?: string;
            /** Format: date-time */
            createdAt: string;
            description?: string;
            id: string;
            name: string;
            /** Format: int64 */
            openInviteCount?: number;
            /** Format: int64 */
            studentCount?: number;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version?: number;
        };
        ClassMemberPage: {
            hasNext?: boolean;
            items: components["schemas"]["ClassMemberView"][];
            nextCursor?: string;
        };
        ClassMemberView: {
            /** Format: date-time */
            joinedAt: string;
            name: string;
            /** Format: date-time */
            removedAt?: string;
            studentId: string;
        };
        ClassPage: {
            hasNext?: boolean;
            items: components["schemas"]["ClassListItemView"][];
            nextCursor?: string;
            totals: components["schemas"]["ClassTotalsView"];
        };
        ClassPostPage: {
            hasNext?: boolean;
            items: components["schemas"]["ClassPostView"][];
            nextCursor?: string;
        };
        ClassPostRequest: {
            body: string;
            title: string;
        };
        ClassPostsRequest: {
            body: string;
            classIds: string[];
            publish: boolean;
            title: string;
        };
        ClassPostView: {
            body: string;
            classId: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            editedAt?: string;
            id: string;
            pinned?: boolean;
            /** Format: date-time */
            publishedAt?: string;
            /** @enum {string} */
            state: "DRAFT" | "PUBLISHED";
            title: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version?: number;
        };
        ClassRequest: {
            description?: string;
            name: string;
        };
        ClassTotalsView: {
            /** Format: int64 */
            activeClasses?: number;
            /** Format: int64 */
            openInvites?: number;
            /** Format: int64 */
            students?: number;
        };
        ClassView: {
            archived?: boolean;
            /** Format: date-time */
            archivedAt?: string;
            /** Format: date-time */
            createdAt: string;
            description?: string;
            id: string;
            name: string;
            /** Format: int64 */
            openInviteCount?: number;
            /** Format: int64 */
            studentCount?: number;
            teacherName: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version?: number;
        };
        ClientFeatureFlags: {
            /** @description Whether classes are open. */
            classes: boolean;
            /** @description Whether exams and everything made of exam questions are open. */
            exams: boolean;
            /** @description Whether an exam can be taken through its link without an account. */
            guestExamLinks: boolean;
            /** @description Whether review cards, saved items and streaks are open. */
            myLearning: boolean;
            /** @description Whether the notification list has a search box. */
            notificationSearch: boolean;
            /** @description Whether self-study video and flashcard review are released. */
            videoTranscripts: boolean;
        };
        CloseRoundRequest: {
            confirmRunning?: boolean;
            reason?: string;
        };
        ContentEntry: {
            id?: string;
            text?: string;
        };
        CourseDetailsRequest: {
            description: string;
            name: string;
        };
        CourseListItemView: {
            /** Format: date-time */
            activatedAt?: string;
            code: string;
            /** Format: date-time */
            createdAt: string;
            id: string;
            name: string;
            /** @enum {string} */
            status: "DRAFT" | "ACTIVE" | "ARCHIVED";
        };
        CoursePage: {
            hasNext: boolean;
            items: components["schemas"]["CourseListItemView"][];
            nextCursor?: string;
        };
        CourseView: {
            /** Format: date-time */
            activatedAt?: string;
            /** Format: date-time */
            archivedAt?: string;
            code: string;
            /** Format: date-time */
            createdAt: string;
            description: string;
            id: string;
            name: string;
            /** @enum {string} */
            status: "DRAFT" | "ACTIVE" | "ARCHIVED";
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
        };
        CreatedAssignmentReminderView: {
            id: string;
            /** Format: int32 */
            recipientCount: number;
            /** Format: date-time */
            sentAt: string;
        };
        CreatedLiveChallengeView: {
            id: string;
            /** Format: int32 */
            questionCount: number;
            /** Format: int32 */
            skippedCount: number;
        };
        CreatedRoundReminderView: {
            id: string;
            /** Format: int32 */
            recipientCount?: number;
            /** Format: date-time */
            sentAt: string;
        };
        CreateGuestRequest: {
            email?: string;
            name?: string;
        };
        CreateLiveChallengeRequest: {
            classId: string;
            confirmExamInUse?: boolean;
            examId: string;
            settings?: components["schemas"]["LiveSettings"];
        };
        CreateRoundRequest: {
            draft?: boolean;
            questionSetId: string;
            settings: components["schemas"]["RoundSettingsRequest"];
        };
        DayRatingsView: {
            /** Format: int32 */
            again: number;
            /** Format: int32 */
            easy: number;
            /** Format: int32 */
            good: number;
            /** Format: int32 */
            hard: number;
        };
        DeckRefView: {
            id: string;
            /** @enum {string} */
            kind: "OWN" | "VIDEO" | "LESSON";
            title?: string;
        };
        DeckView: {
            /** Format: int32 */
            due: number;
            /** Format: int32 */
            fresh: number;
            id: string;
            /** @enum {string} */
            kind: "OWN" | "VIDEO" | "LESSON";
            title?: string;
            /** Format: int32 */
            total: number;
        };
        DeletedUserView: {
            /** @enum {string} */
            outcome: "DELETED" | "ANONYMISED";
        };
        DeviceEventPage: {
            hasNext?: boolean;
            items: components["schemas"]["DeviceEventView"][];
            nextCursor?: string;
        };
        DeviceEventView: {
            actorName?: string;
            /** Format: date-time */
            at: string;
            classNames: string[];
            guest: boolean;
            id: string;
            /** @enum {string} */
            kind: "DEVICE_IN_USE" | "MISMATCH" | "SESSION_REBOUND" | "RECOVERY_GRANTED" | "RECOVERED";
            personName: string;
            reason?: string;
            roundId: string;
            roundName: string;
            studentId?: string;
        };
        DictationView: {
            /** Format: int32 */
            accuracy: number;
            tokens: components["schemas"]["TokenView"][];
        };
        ExamAssignmentDetail: {
            /** Format: int32 */
            durationMinutes?: number;
            instructions: components["schemas"]["RichDocument"];
            item: components["schemas"]["AssignmentItem"];
            /** @enum {string} */
            latePolicy: "REJECT" | "UNTIL_CLOSE";
            /** Format: int32 */
            leaveLimit?: number;
            /** Format: int32 */
            maxAttempts?: number;
            /** @enum {string} */
            mode: "EXAM" | "PRACTICE" | "HOMEWORK";
            notice: components["schemas"]["RichDocument"];
            paperHeader?: string;
            /** Format: int32 */
            questionCount?: number;
            releaseAtHandIn?: boolean;
            requireFullScreen?: boolean;
            totalPoints: number;
        };
        ExamLinkView: {
            assignment?: components["schemas"]["AssignmentItem"];
            /** Format: date-time */
            closesAt?: string;
            /** Format: int32 */
            durationMinutes?: number;
            guestName?: string;
            /** Format: int32 */
            leaveLimit?: number;
            /** Format: int32 */
            maxAttempts?: number;
            /** Format: date-time */
            opensAt?: string;
            /** Format: int32 */
            questionCount?: number;
            releaseAtHandIn?: boolean;
            requireFullScreen?: boolean;
            roundId?: string;
            /** @enum {string} */
            state: "NOT_YET" | "OPEN" | "CLOSED";
            teacherName: string;
            title: string;
            /** @enum {string} */
            viewer: "OWNER" | "NEW" | "SEATED";
        };
        ExamLockPage: {
            hasNext?: boolean;
            items: components["schemas"]["ExamLockView"][];
            nextCursor?: string;
        };
        ExamLockView: {
            attemptId: string;
            classNames: string[];
            /** Format: date-time */
            deadlineAt: string;
            guest: boolean;
            personName: string;
            recoverable: boolean;
            roundId: string;
            roundName: string;
            /** Format: date-time */
            startedAt: string;
            /** @enum {string} */
            state: "LOCKED" | "RECOVERY_PENDING";
            studentId?: string;
        };
        FacetCountView: {
            /** Format: int64 */
            count: number;
            value: string;
        };
        FeedbackReceiptView: {
            /** Format: date-time */
            createdAt: string;
            id: string;
        };
        FeedbackSenderView: {
            displayName?: string;
            email?: string;
            id: string;
        };
        ForecastDayView: {
            /** Format: int32 */
            count: number;
            /** Format: date */
            day: string;
        };
        ForgotPasswordRequest: {
            /** Format: email */
            email: string;
        };
        GradebookExportRequest: {
            classId?: string;
            /** Format: date-time */
            handedInFrom?: string;
            /** Format: date-time */
            handedInTo?: string;
            maxScore?: number;
            minScore?: number;
            q?: string;
            roundId?: string;
            /** @enum {string} */
            status?: "HANDED_IN" | "LATE" | "NOT_HANDED_IN" | "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
        };
        GradebookExportView: {
            /** Format: date-time */
            exportedAt: string;
            rows: components["schemas"]["GradebookRowView"][];
            teacherName: string;
        };
        GradebookFiguresView: {
            average?: number;
            /** Format: int64 */
            handedIn?: number;
            highest?: number;
            lowest?: number;
            /** Format: int64 */
            rows?: number;
            /** Format: int64 */
            waiting?: number;
        };
        GradebookPage: {
            hasNext?: boolean;
            items: components["schemas"]["GradebookRowView"][];
            nextCursor?: string;
        };
        GradebookRowView: {
            attemptId?: string;
            classId?: string;
            className?: string;
            /** Format: date-time */
            dueAt?: string;
            email?: string;
            /** @enum {string} */
            entry: "AUDIENCE" | "LINK";
            /** Format: date-time */
            givenAt: string;
            guestId?: string;
            /** Format: date-time */
            handedInAt?: string;
            /** @enum {string} */
            handInStatus: "HANDED_IN" | "LATE" | "NOT_HANDED_IN";
            /** @enum {string} */
            markingStatus?: "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
            maxScore?: number;
            name: string;
            roundId: string;
            roundName: string;
            score?: number;
            scoreOutOfTen?: number;
            studentId?: string;
        };
        GradeEntryView: {
            automatic?: boolean;
            /** Format: date-time */
            gradedAt: string;
            gradedByName?: string;
            maxScore: number;
            /** Format: int32 */
            number?: number;
            /** Format: int32 */
            pendingCount?: number;
            reason?: string;
            score: number;
        };
        GradeHistoryView: {
            items: components["schemas"]["GradeEntryView"][];
        };
        GradeItemRequest: {
            feedback?: string;
            points?: number;
            questionRevisionId?: string;
        };
        GradeRequest: {
            /** Format: int32 */
            gradeNumber?: number;
            items: components["schemas"]["GradeItemRequest"][];
            reason?: string;
        };
        GuestKeyView: {
            key: string;
        };
        GuidePreferencesView: {
            items: components["schemas"]["GuidePreferenceView"][];
        };
        GuidePreferenceView: {
            enabled: boolean;
            key: string;
            /** @enum {string} */
            role: "TEACHER" | "STUDENT";
        };
        HiddenVideoPageView: {
            items: components["schemas"]["HiddenVideoView"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        HiddenVideoView: {
            channelName?: string;
            /** Format: date-time */
            hiddenAt: string;
            /** Format: int32 */
            learners: number;
            reason?: string;
            title?: string;
            videoId: string;
        };
        HomeBlockHomeReview: {
            available: boolean;
            data?: components["schemas"]["HomeReview"];
        };
        HomeBlockHomeStreak: {
            available: boolean;
            data?: components["schemas"]["HomeStreak"];
        };
        HomeBlockHomeStudyTime: {
            available: boolean;
            data?: components["schemas"]["HomeStudyTime"];
        };
        HomeBlockHomeVideos: {
            available: boolean;
            data?: components["schemas"]["HomeVideos"];
        };
        HomeBlockLearnerAssignmentsBlock: {
            available: boolean;
            data?: components["schemas"]["LearnerAssignmentsBlock"];
        };
        HomeBlockLearnerClassesBlock: {
            available: boolean;
            data?: components["schemas"]["LearnerClassesBlock"];
        };
        HomeBlockLearnerResultsBlock: {
            available: boolean;
            data?: components["schemas"]["LearnerResultsBlock"];
        };
        HomeBlockTeacherClassesBlock: {
            available: boolean;
            data?: components["schemas"]["TeacherClassesBlock"];
        };
        HomeBlockTeacherLessonsBlock: {
            available: boolean;
            data?: components["schemas"]["TeacherLessonsBlock"];
        };
        HomeBlockTeacherRoundsBlock: {
            available: boolean;
            data?: components["schemas"]["TeacherRoundsBlock"];
        };
        HomeDueCard: {
            /** @enum {string} */
            cardType: "WORD" | "SENTENCE";
            id: string;
            text: string;
        };
        HomeLesson: {
            classNames: string[];
            /** Format: int32 */
            completed?: number;
            /** Format: date-time */
            dueAt: string;
            lessonId: string;
            /** Format: int32 */
            overdue?: number;
            /** Format: int32 */
            students?: number;
            title: string;
        };
        HomeResult: {
            attemptId: string;
            className?: string;
            examTitle: string;
            late: boolean;
            maxScore?: number;
            name: string;
            /** @enum {string} */
            resultStatus: "WAITING" | "RELEASED";
            score?: number;
            /** Format: date-time */
            submittedAt: string;
        };
        HomeReview: {
            /** Format: int64 */
            due?: number;
            /** Format: int64 */
            learned?: number;
            next: components["schemas"]["HomeDueCard"][];
        };
        HomeRound: {
            /** Format: double */
            averageShare?: number;
            classNames: string[];
            /** Format: date-time */
            closesAt?: string;
            /** Format: date-time */
            dueAt?: string;
            examTitle: string;
            id: string;
            /** @enum {string} */
            mode: "EXAM" | "PRACTICE" | "HOMEWORK";
            name: string;
            /** Format: date-time */
            opensAt?: string;
            /** Format: int32 */
            participants?: number;
            /** Format: int32 */
            ready?: number;
            /** @enum {string} */
            state: "DRAFT" | "SCHEDULED" | "OPEN" | "CLOSED" | "CANCELLED" | "ARCHIVED";
            /** Format: int32 */
            submitted?: number;
            /** Format: int32 */
            toGrade?: number;
            totalPoints: number;
        };
        HomeStreak: {
            /** Format: int32 */
            days?: number;
            studiedToday?: boolean;
        };
        HomeStudyTime: {
            /** Format: int32 */
            goalMinutes?: number;
            /** Format: int32 */
            minutesToday?: number;
        };
        HomeVideo: {
            channelName?: string;
            /** Format: int32 */
            durationSeconds?: number;
            language?: string;
            /** Format: date-time */
            lastOpenedAt: string;
            /** Format: int64 */
            resumePositionMs?: number;
            title: string;
            transcriptId?: string;
            videoId: string;
        };
        HomeVideos: {
            continueWatching?: components["schemas"]["HomeVideo"];
            recent: components["schemas"]["HomeVideo"][];
        };
        ImportedNote: {
            /** Format: int64 */
            atMs: number;
            body: string;
            /** Format: date-time */
            createdAt: string;
            videoId: string;
        };
        ImportedVideo: {
            channelName?: string;
            /** Format: int32 */
            durationSeconds?: number;
            language?: string;
            /** Format: date-time */
            lastOpenedAt: string;
            title: string;
            videoId: string;
        };
        ImportHiddenGuidesRequest: {
            items: components["schemas"]["Item"][];
        };
        ImportVideoLibraryRequest: {
            notes?: components["schemas"]["ImportedNote"][];
            videos: components["schemas"]["ImportedVideo"][];
        };
        InboxItemResponse: {
            context?: string;
            id: string;
            /** @enum {string} */
            kind: "STUDENT_JOINED" | "ROUND_OPENED" | "REMINDER" | "RESULT_RELEASED" | "HAND_IN" | "CLASS_POST" | "LIVE_CHALLENGE_OPEN" | "DUE_DATE_CHANGED" | "ASSIGNMENT_CANCELLED";
            note?: string;
            /** Format: date-time */
            occurredAt: string;
            /** Format: date-time */
            readAt?: string;
            subject: string;
            targetId: string;
            /** @enum {string} */
            targetType: "CLASS" | "EXAM_ROUND" | "VIDEO_ASSIGNMENT" | "EXAM_ATTEMPT" | "CLASS_POST" | "LIVE_CHALLENGE";
        };
        InboxPage: {
            hasNext: boolean;
            items: components["schemas"]["InboxItemResponse"][];
            /** Format: date-time */
            loadedAt: string;
            nextCursor?: string;
        };
        InviteAcceptRequest: {
            code: string;
        };
        Item: {
            points: number;
            question?: components["schemas"]["QuestionRequest"];
            questionRevisionId?: string;
        };
        KindCountView: {
            /** @enum {string} */
            kind: "SINGLE" | "MULTIPLE" | "TRUE_FALSE" | "STATEMENTS" | "FILL_BLANK" | "ESSAY" | "MATCHING" | "ORDERING" | "VIDEO_FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            /** Format: int64 */
            misses: number;
        };
        LatestPracticeView: {
            items: components["schemas"]["PracticeHistoryEntryView"][];
        };
        LearnerAssignmentsBlock: {
            /** Format: int64 */
            toDo?: number;
            toDoItems: components["schemas"]["AssignmentItem"][];
            /** Format: int64 */
            upcoming?: number;
            upcomingItems: components["schemas"]["AssignmentItem"][];
            /** Format: int64 */
            videosDone?: number;
        };
        LearnerClass: {
            archived?: boolean;
            classId: string;
            name: string;
            teacherName: string;
            /** Format: int64 */
            toDo?: number;
        };
        LearnerClassesBlock: {
            items: components["schemas"]["LearnerClass"][];
            /** Format: int64 */
            total?: number;
        };
        LearnerCourseResponse: {
            /** Format: date-time */
            activatedAt?: string;
            code: string;
            description: string;
            id: string;
            name: string;
        };
        LearnerHomeView: {
            assignments: components["schemas"]["HomeBlockLearnerAssignmentsBlock"];
            classes: components["schemas"]["HomeBlockLearnerClassesBlock"];
            results: components["schemas"]["HomeBlockLearnerResultsBlock"];
            review: components["schemas"]["HomeBlockHomeReview"];
            streak: components["schemas"]["HomeBlockHomeStreak"];
            studyTime: components["schemas"]["HomeBlockHomeStudyTime"];
            videos: components["schemas"]["HomeBlockHomeVideos"];
        };
        LearnerResultsBlock: {
            /** Format: double */
            averageShare?: number;
            /** Format: int64 */
            handedIn?: number;
            items: components["schemas"]["HomeResult"][];
            /** Format: int64 */
            waiting?: number;
        };
        LeaveRequest: {
            clientEventId?: string;
            /** @enum {string} */
            kind?: "LEFT" | "FULL_SCREEN_LEFT";
            /** Format: date-time */
            leftAt?: string;
            /** Format: date-time */
            returnedAt?: string;
        };
        LeaveStateView: {
            /** Format: date-time */
            handedInAt?: string;
            /** @enum {string} */
            handInKind?: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
            /** Format: int32 */
            leaveCount?: number;
            /** Format: int32 */
            leaveLimit?: number;
            /** @enum {string} */
            state: "RUNNING" | "HANDED_IN";
        };
        LessonAnswerView: {
            grading?: components["schemas"]["PracticeGradingView"];
            progress: components["schemas"]["MyLessonProgressView"];
            sentenceCardCreated: boolean;
        };
        LessonContentRequest: {
            channelName?: string;
            convertedFrom?: string;
            cues?: components["schemas"]["LessonCueRequest"][];
            /** Format: int32 */
            durationSeconds?: number;
            keyCueIndexes?: number[];
            language: string;
            /** @enum {string} */
            readingStyle?: "PINYIN" | "ZHUYIN";
            title?: string;
            transcriptId?: string;
            videoId: string;
            words?: components["schemas"]["LessonWordRequest"][];
        };
        LessonContentView: {
            channelName: string;
            convertedFrom?: string;
            cues: components["schemas"]["LessonCueView"][];
            /** Format: int32 */
            durationSeconds: number;
            keyCueIndexes: number[];
            language: string;
            /** @enum {string} */
            readingStyle?: "PINYIN" | "ZHUYIN";
            title: string;
            transcriptId?: string;
            videoId: string;
            words: components["schemas"]["LessonWordView"][];
        };
        LessonCueRequest: {
            /** Format: int64 */
            endMs: number;
            /** @enum {string} */
            flag?: "UNCLEAR" | "LONG";
            readingPieces?: components["schemas"]["ReadingPieceRequest"][];
            /** Format: int64 */
            startMs: number;
            text: string;
            translation?: string;
        };
        LessonCueView: {
            /** Format: int64 */
            endMs: number;
            /** @enum {string} */
            flag?: "UNCLEAR" | "LONG";
            readingPieces: components["schemas"]["ReadingPieceView"][];
            /** Format: int64 */
            startMs: number;
            text: string;
            translation?: string;
        };
        LessonDraftView: {
            /** Format: date-time */
            draftSavedAt: string;
            /** Format: int64 */
            version: number;
        };
        LessonEmbeddingRequest: {
            refused: boolean;
        };
        LessonWordRequest: {
            /** Format: int32 */
            cueIndex: number;
            id: string;
            meaning: string;
            word: string;
        };
        LessonWordView: {
            /** Format: int32 */
            cueIndex: number;
            id: string;
            meaning: string;
            word: string;
        };
        LibraryImportView: {
            /** Format: int32 */
            notesAdded: number;
            /** Format: int32 */
            videosChanged: number;
        };
        LibraryVideoPage: {
            hasNext: boolean;
            items: components["schemas"]["LibraryVideoView"][];
            nextCursor?: string;
        };
        LibraryVideoView: {
            channelName?: string;
            /** Format: int32 */
            durationSeconds?: number;
            language?: string;
            /** Format: date-time */
            lastOpenedAt: string;
            /** Format: int64 */
            resumePositionMs: number;
            title: string;
            transcriptId?: string;
            /** Format: int64 */
            version: number;
            videoId: string;
        };
        LiveAnswerAcceptedMessage: {
            choices: string[];
            /** Format: int32 */
            position: number;
        };
        LiveAnswerCommand: {
            choices: string[];
            /** Format: int32 */
            position: number;
        };
        LiveAnswerRefusedMessage: {
            /** Format: int32 */
            position: number;
            /** @enum {string} */
            reason: "NOT_OPEN" | "TOO_LATE" | "INVALID" | "NOT_PLAYER" | "NOT_STORED";
        };
        LiveAnswerResultView: {
            choices: string[];
            correct: boolean;
            /** Format: int32 */
            points: number;
            /** Format: int32 */
            position: number;
        };
        LiveChallengeHeadView: {
            classId: string;
            className?: string;
            /** Format: date-time */
            createdAt: string;
            examId: string;
            examTitle: string;
            /** Format: date-time */
            finishedAt?: string;
            id: string;
            /** @enum {string} */
            phase: "LOBBY" | "PREPARE" | "OPEN" | "CLOSING" | "REVEAL" | "FINISHED" | "CANCELLED";
            /** Format: int32 */
            playerCount: number;
            /** Format: int32 */
            position: number;
            /** Format: int32 */
            questionCount: number;
            settings: components["schemas"]["LiveSettings"];
            /** Format: int32 */
            skippedCount: number;
            /** Format: date-time */
            startedAt?: string;
            /** @enum {string} */
            state: "OPEN" | "FINISHED" | "CANCELLED";
            teacherName: string;
        };
        LiveChallengePage: {
            hasNext?: boolean;
            items: components["schemas"]["LiveChallengeHeadView"][];
            nextCursor?: string;
        };
        LiveChallengeView: {
            challenge: components["schemas"]["LiveChallengeHeadView"];
            results?: components["schemas"]["LiveResultsView"];
        };
        LiveErrorMessage: {
            code: string;
        };
        LiveFinishedMessage: {
            leaderboard: components["schemas"]["LiveStanding"][];
            /** Format: int32 */
            moreAtLastRank: number;
            /** @enum {string} */
            phase: "LOBBY" | "PREPARE" | "OPEN" | "CLOSING" | "REVEAL" | "FINISHED" | "CANCELLED";
            /** Format: int32 */
            playerCount: number;
            you?: components["schemas"]["LiveOwnResult"];
        };
        LiveHostCommand: {
            /** @enum {string} */
            phase: "LOBBY" | "PREPARE" | "OPEN" | "CLOSING" | "REVEAL" | "FINISHED" | "CANCELLED";
            /** Format: int32 */
            position: number;
        };
        LiveLobbyMessage: {
            /** Format: int32 */
            connectedCount: number;
            /** Format: int32 */
            playerCount: number;
            players: components["schemas"]["LivePlayer"][];
        };
        LiveOption: {
            id: string;
            text?: string;
        };
        LiveOptionCount: {
            /** Format: int32 */
            count: number;
            id: string;
        };
        LiveOwnResult: {
            choices: string[];
            correct: boolean;
            /** Format: int32 */
            earned: number;
            /** Format: int32 */
            points: number;
            /** Format: int32 */
            previousRank?: number;
            /** Format: int32 */
            rank?: number;
        };
        LivePicture: {
            /** Format: date-time */
            expiresAt: string;
            ref: string;
            url: string;
        };
        LivePingCommand: {
            /** Format: int64 */
            sentAt: number;
        };
        LivePlayer: {
            connected: boolean;
            name: string;
            playerId: string;
            /** Format: int32 */
            points: number;
        };
        LivePlayerResultView: {
            answers: components["schemas"]["LiveAnswerResultView"][];
            /** Format: int32 */
            correctCount: number;
            name: string;
            playerId: string;
            /** Format: int32 */
            points: number;
            /** Format: int32 */
            rank: number;
        };
        LivePongMessage: {
            /** Format: int64 */
            sentAt: number;
            /** Format: int64 */
            serverTime: number;
        };
        LiveProgressMessage: {
            /** Format: int32 */
            answeredCount: number;
            answeredPlayerIds: string[];
            /** Format: int32 */
            connectedCount: number;
            /** Format: int32 */
            position: number;
        };
        LiveQuestionClosedMessage: {
            /** Format: int32 */
            answeredCount: number;
            correctChoices: string[];
            explanation?: string;
            last: boolean;
            leaderboard: components["schemas"]["LiveStanding"][];
            /** Format: int32 */
            moreAtLastRank: number;
            /** Format: date-time */
            nextAt?: string;
            nextPictures: components["schemas"]["LivePicture"][];
            optionCounts: components["schemas"]["LiveOptionCount"][];
            paused: boolean;
            pictures: components["schemas"]["LivePicture"][];
            /** Format: int32 */
            playerCount: number;
            /** Format: int32 */
            position: number;
            voided: boolean;
            you?: components["schemas"]["LiveOwnResult"];
        };
        LiveQuestionClosingMessage: {
            /** Format: int32 */
            position: number;
            saving: boolean;
        };
        LiveQuestionOpenMessage: {
            /** Format: date-time */
            closesAt: string;
            /** Format: date-time */
            opensAt: string;
            options: components["schemas"]["LiveOption"][];
            pictures: components["schemas"]["LivePicture"][];
            /** Format: int32 */
            position: number;
            prompt: string;
            /** Format: int32 */
            questionCount: number;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        LiveQuestionPrepareMessage: {
            /** Format: date-time */
            opensAt: string;
            pictures: components["schemas"]["LivePicture"][];
            /** Format: int32 */
            position: number;
            prompt: string;
            /** Format: int32 */
            questionCount: number;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        LiveQuestionResultView: {
            /** Format: int32 */
            answeredCount: number;
            correctChoices: string[];
            explanation?: string;
            optionCounts: components["schemas"]["LiveOptionCount"][];
            options: components["schemas"]["LiveOption"][];
            /** Format: int32 */
            position: number;
            prompt: string;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
            voided: boolean;
        };
        LiveRemovedMessage: {
            /** @enum {string} */
            reason: "BY_TEACHER" | "LEFT_CLASS" | "ROOM_FULL";
        };
        LiveRemovePlayerCommand: {
            /** @enum {string} */
            phase: "LOBBY" | "PREPARE" | "OPEN" | "CLOSING" | "REVEAL" | "FINISHED" | "CANCELLED";
            playerId: string;
            /** Format: int32 */
            position: number;
        };
        LiveResultsView: {
            players: components["schemas"]["LivePlayerResultView"][];
            questions: components["schemas"]["LiveQuestionResultView"][];
        };
        LiveRoomPausedMessage: {
            /** Format: date-time */
            nextAt?: string;
            paused: boolean;
        };
        LiveSettings: {
            /** Format: int32 */
            secondsPerQuestion: number;
            showLeaderboard: boolean;
            speedPoints: boolean;
        };
        LiveSnapshotMessage: {
            answered?: string[];
            challengeId: string;
            closed?: components["schemas"]["LiveQuestionClosedMessage"];
            lobby: components["schemas"]["LiveLobbyMessage"];
            /** Format: date-time */
            nextAt?: string;
            paused: boolean;
            /** @enum {string} */
            phase: "LOBBY" | "PREPARE" | "OPEN" | "CLOSING" | "REVEAL" | "FINISHED" | "CANCELLED";
            /** Format: int32 */
            position: number;
            prepare?: components["schemas"]["LiveQuestionPrepareMessage"];
            progress?: components["schemas"]["LiveProgressMessage"];
            question?: components["schemas"]["LiveQuestionOpenMessage"];
            /** Format: int32 */
            questionCount: number;
            /** Format: int32 */
            rank?: number;
            /** @enum {string} */
            role: "HOST" | "PLAYER";
            /** Format: date-time */
            serverTime: string;
            settings: components["schemas"]["LiveSettings"];
            you?: components["schemas"]["LivePlayer"];
        };
        LiveStanding: {
            /** Format: int32 */
            earned: number;
            name: string;
            playerId: string;
            /** Format: int32 */
            points: number;
            /** Format: int32 */
            previousRank?: number;
            /** Format: int32 */
            rank: number;
        };
        LiveTicketView: {
            /** Format: date-time */
            expiresAt: string;
            ticket: string;
            url: string;
        };
        LoginRequest: {
            /** Format: email */
            email: string;
            password: string;
        };
        LogoutRequest: {
            refreshToken: string;
        };
        LookUpWordMeaningRequest: {
            line: string;
            sourceLanguage: string;
            targetLanguage: string;
            transcriptId?: string;
            word: string;
        };
        MailSettingsRequest: {
            /** Format: email */
            fromAddress: string;
            fromName: string;
            host: string;
            password?: string;
            /** Format: int32 */
            port: number;
            /** @enum {string} */
            security: "STARTTLS" | "TLS";
            username?: string;
        };
        MailSettingsView: {
            /** @description Whether a setting is stored. */
            configured: boolean;
            fromAddress?: string;
            fromName?: string;
            host?: string;
            /** Format: date-time */
            lastTestAt?: string;
            /** @enum {string} */
            lastTestOutcome?: "SENT" | "CANNOT_CONNECT" | "CERTIFICATE" | "SIGN_IN_REFUSED" | "SENDER_REFUSED" | "FAILED";
            /** @description Whether account mail can be sent at all. */
            mailAvailable: boolean;
            /** Format: date-time */
            passwordChangedAt?: string;
            passwordSet: boolean;
            /** Format: int32 */
            port?: number;
            /** @enum {string} */
            security?: "STARTTLS" | "TLS";
            /** Format: date-time */
            updatedAt?: string;
            /** @description Name of the administrator who saved it. */
            updatedByName?: string;
            username?: string;
            /** Format: int64 */
            version: number;
        };
        MailTestResult: {
            /** @enum {string} */
            outcome: "SENT" | "CANNOT_CONNECT" | "CERTIFICATE" | "SIGN_IN_REFUSED" | "SENDER_REFUSED" | "FAILED";
        };
        MaintenanceView: {
            enabled: boolean;
            message: string;
            title: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
        };
        MediaUploadRequest: {
            contentType: string;
            /** Format: int64 */
            sizeBytes: number;
        };
        MediaUploadView: {
            /** Format: date-time */
            expiresAt: string;
            headers: {
                [key: string]: string;
            };
            id: string;
            uploadUrl: string;
        };
        MediaUrlView: {
            /** Format: date-time */
            expiresAt: string;
            /** Format: int32 */
            height?: number;
            url: string;
            /** Format: int32 */
            width?: number;
        };
        MediaView: {
            contentType: string;
            /** Format: int32 */
            height?: number;
            id: string;
            /** Format: int64 */
            sizeBytes?: number;
            /** Format: int32 */
            width?: number;
        };
        MissedQuestionView: {
            id: string;
            /** Format: int32 */
            misses: number;
        };
        MistakeAnswerView: {
            optionIds?: string[];
            text?: string;
        };
        MistakeOptionView: {
            correct: boolean;
            id: string;
            text: string;
        };
        MistakeOriginPageView: {
            items: components["schemas"]["MistakeOriginView"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        MistakeOriginView: {
            /** Format: date-time */
            at: string;
            attemptId?: string;
            formerClass: boolean;
            key: string;
            note: string;
            setId?: string;
            /** @enum {string} */
            source: "EXAM" | "VIDEO" | "OWN_SET";
            title: string;
        };
        MistakePageView: {
            /** Format: int64 */
            fixed: number;
            items: components["schemas"]["MistakeView"][];
            /** Format: int64 */
            open: number;
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        MistakeQuestionView: {
            accepted: string[];
            explanation?: string;
            options: components["schemas"]["MistakeOptionView"][];
            prompt: string;
        };
        MistakeRetryView: {
            correct: boolean;
            entry: components["schemas"]["MistakeView"];
        };
        MistakeSentenceView: {
            /** Format: int64 */
            endMs: number;
            language: string;
            /** Format: int64 */
            startMs: number;
            text: string;
            transcriptId?: string;
            translation?: string;
            videoId: string;
            videoTitle: string;
        };
        MistakeSummaryView: {
            /** Format: int64 */
            hiddenExams: number;
            kinds: components["schemas"]["KindCountView"][];
            recentlyFixed: components["schemas"]["MistakeView"][];
            /** Format: int64 */
            resultOnly: number;
            sources: components["schemas"]["SourceCountView"][];
        };
        MistakeView: {
            answer?: components["schemas"]["MistakeAnswerView"];
            /** Format: date-time */
            fixedAt?: string;
            id: string;
            /** @enum {string} */
            kind: "SINGLE" | "MULTIPLE" | "TRUE_FALSE" | "STATEMENTS" | "FILL_BLANK" | "ESSAY" | "MATCHING" | "ORDERING" | "VIDEO_FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            /** Format: date-time */
            lastMissedAt: string;
            /** Format: int32 */
            misses: number;
            origins: components["schemas"]["MistakeOriginView"][];
            question?: components["schemas"]["MistakeQuestionView"];
            questionId?: string;
            sentence?: components["schemas"]["MistakeSentenceView"];
            setId?: string;
            /** @enum {string} */
            source: "EXAM" | "VIDEO" | "OWN_SET";
            /** @enum {string} */
            state: "OPEN" | "FIXED";
        };
        MockAnswerRequest: {
            choiceIds?: string[];
            questionId: string;
            statements?: components["schemas"]["MockStatementRequest"][];
            text?: string;
        };
        MockAnswersRequest: {
            answers: components["schemas"]["MockAnswerRequest"][];
        };
        MockAnswerView: {
            choiceIds: string[];
            questionId: string;
            statements: components["schemas"]["MockStatementView"][];
            text: string;
        };
        MockChoiceView: {
            correct?: boolean;
            id: string;
            text: string;
        };
        MockExamListItemView: {
            id: string;
            /** Format: int32 */
            markedCount?: number;
            /** Format: int32 */
            questionCount: number;
            /** Format: int32 */
            rightCount?: number;
            score?: number;
            /** Format: date-time */
            startedAt: string;
            /** Format: date-time */
            submittedAt?: string;
        };
        MockExamPageView: {
            items: components["schemas"]["MockExamListItemView"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        MockExamView: {
            answers: components["schemas"]["MockAnswerView"][];
            /** Format: date-time */
            deadlineAt?: string;
            id: string;
            /** Format: int32 */
            markedCount?: number;
            practiceSetId: string;
            questions: components["schemas"]["MockQuestionView"][];
            /** Format: int64 */
            remainingSeconds?: number;
            /** Format: int32 */
            rightCount?: number;
            score?: number;
            /** Format: date-time */
            startedAt: string;
            /** Format: date-time */
            submittedAt?: string;
            /** Format: int32 */
            timeLimitMinutes?: number;
        };
        MockQuestionView: {
            answer?: string;
            choices: components["schemas"]["MockChoiceView"][];
            explanation?: string;
            id: string;
            /** @enum {string} */
            kind: "SINGLE" | "MULTIPLE" | "TRUE_FALSE" | "STATEMENTS" | "FILL_BLANK" | "ESSAY" | "MATCHING" | "ORDERING" | "VIDEO_FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            /** @enum {string} */
            mark?: "CORRECT" | "PARTIAL" | "WRONG" | "SELF_CHECK";
            prompt: string;
        };
        MockStatementRequest: {
            choiceId: string;
            value: boolean;
        };
        MockStatementView: {
            choiceId: string;
            value: boolean;
        };
        MyCapabilitiesView: {
            permissions: string[];
            /** @enum {string} */
            relationship: "OWNER" | "INSTRUCTOR" | "LEARNER" | "NONE";
            scope: string;
        };
        MyClassListItemView: {
            archived?: boolean;
            description?: string;
            id: string;
            /** Format: date-time */
            joinedAt: string;
            name: string;
            /** Format: int64 */
            studentCount?: number;
            teacherName: string;
        };
        MyClassmatePage: {
            hasNext?: boolean;
            items: string[];
            nextCursor?: string;
        };
        MyClassPostPage: {
            hasNext?: boolean;
            items: components["schemas"]["MyClassPostView"][];
            nextCursor?: string;
        };
        MyClassPostView: {
            authorName?: string;
            body: string;
            classId: string;
            className: string;
            /** Format: date-time */
            editedAt?: string;
            id: string;
            pinned?: boolean;
            /** Format: date-time */
            publishedAt: string;
            title: string;
        };
        MyClassView: {
            archived?: boolean;
            description?: string;
            id: string;
            /** Format: date-time */
            joinedAt: string;
            name: string;
            /** Format: int64 */
            studentCount?: number;
            teacherName: string;
        };
        MyLessonProgressView: {
            /** Format: date-time */
            completedAt?: string;
            /** Format: date-time */
            finishedAt?: string;
            late: boolean;
            quiz?: components["schemas"]["MyQuizView"];
            savedWordIds: string[];
            sentences: components["schemas"]["SentenceProgressView"][];
        };
        MyLiveChallengeItemView: {
            challenge: components["schemas"]["LiveChallengeHeadView"];
            mine?: components["schemas"]["MyLiveStandingView"];
        };
        MyLiveChallengePage: {
            hasNext?: boolean;
            items: components["schemas"]["MyLiveChallengeItemView"][];
            nextCursor?: string;
        };
        MyLiveChallengeView: {
            challenge: components["schemas"]["LiveChallengeHeadView"];
            result?: components["schemas"]["MyLiveResultView"];
        };
        MyLiveResultView: {
            answers: components["schemas"]["LiveAnswerResultView"][];
            /** Format: int32 */
            correctCount: number;
            /** Format: int32 */
            playerCount: number;
            /** Format: int32 */
            points: number;
            questions: components["schemas"]["LiveQuestionResultView"][];
            /** Format: int32 */
            rank?: number;
        };
        MyLiveStandingView: {
            /** Format: int32 */
            points: number;
            /** Format: int32 */
            rank?: number;
        };
        MyQuizView: {
            name: string;
            roundId: string;
            /** @enum {string} */
            state: "NONE" | "HANDED_IN" | "MISSED" | "WAITING";
        };
        MyResultCountsView: {
            /** Format: double */
            averageShare?: number;
            /** Format: int64 */
            handedIn: number;
            /** Format: int64 */
            waiting: number;
        };
        MyResultPage: {
            hasNext?: boolean;
            items: components["schemas"]["MyResultView"][];
            nextCursor?: string;
        };
        MyResultView: {
            attemptId: string;
            className?: string;
            examTitle: string;
            late: boolean;
            maxScore?: number;
            name: string;
            /** @enum {string} */
            resultStatus: "WAITING" | "RELEASED";
            score?: number;
            /** Format: date-time */
            submittedAt: string;
        };
        MyTeachingView: {
            /** @enum {string} */
            status: "TEACHING" | "AVAILABLE" | "SWITCHED_OFF" | "REMOVED";
        };
        MyVideoAssignmentView: {
            className: string;
            content?: components["schemas"]["LessonContentView"];
            /** Format: date-time */
            dueAt: string;
            id: string;
            /** Format: int32 */
            keySentenceCount: number;
            open: boolean;
            /** Format: date-time */
            opensAt: string;
            progress: components["schemas"]["MyLessonProgressView"];
            steps: ("WATCH" | "SHADOW" | "DICTATION")[];
            title: string;
            words: components["schemas"]["LessonWordView"][];
        };
        NotificationContentRequest: {
            /** @enum {string} */
            audience: "ALL" | "STAFF";
            body: string;
            /** @enum {string} */
            severity: "INFO" | "WARNING" | "CRITICAL";
            title: string;
        };
        NotificationListItemView: {
            /** @enum {string} */
            audience: "ALL" | "STAFF";
            code: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            publishedAt?: string;
            /** @enum {string} */
            severity: "INFO" | "WARNING" | "CRITICAL";
            /** @enum {string} */
            status: "DRAFT" | "PUBLISHED" | "ARCHIVED";
            title: string;
        };
        NotificationPage: {
            hasNext: boolean;
            items: components["schemas"]["NotificationListItemView"][];
            nextCursor?: string;
        };
        NotificationStatsResponse: {
            /** Format: date-time */
            firstPublishedAt?: string;
            /** Format: date-time */
            lastPublishedAt?: string;
            /** Format: int32 */
            publishCount: number;
        };
        NotificationView: {
            /** Format: date-time */
            archivedAt?: string;
            /** @enum {string} */
            audience: "ALL" | "STAFF";
            body: string;
            code: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            publishedAt?: string;
            /** @enum {string} */
            severity: "INFO" | "WARNING" | "CRITICAL";
            /** @enum {string} */
            status: "DRAFT" | "PUBLISHED" | "ARCHIVED";
            title: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
        };
        OAuthAuthorizationRequest: {
            codeChallenge: string;
            nonce: string;
            redirectUri: string;
            state: string;
        };
        OAuthLinkRequest: {
            linkToken: string;
            password: string;
        };
        OAuthSignInRequest: {
            code: string;
            codeVerifier: string;
            nonce: string;
            redirectUri: string;
        };
        OpenLibraryVideoRequest: {
            channelName?: string;
            /** Format: int32 */
            durationSeconds?: number;
            language?: string;
            title: string;
            transcriptId?: string;
        };
        PairChoice: {
            leftId?: string;
            rightId?: string;
        };
        PairMatch: {
            leftId?: string;
            rightId?: string;
        };
        Paper: {
            attemptId?: string;
            /** Format: int32 */
            gradeNumber?: number;
            guestId?: string;
            studentId?: string;
        };
        PaperLeaveView: {
            /** @enum {string} */
            kind: "LEFT" | "FULL_SCREEN_LEFT";
            /** Format: date-time */
            leftAt: string;
            /** Format: date-time */
            returnedAt?: string;
        };
        PaperQuestionView: {
            answerKey?: components["schemas"]["AnswerKey"];
            content: components["schemas"]["QuestionContent"];
            explanation?: string;
            feedback?: string;
            manual?: boolean;
            maxPoints: number;
            points?: number;
            prompt: string;
            questionRevisionId: string;
            response: components["schemas"]["AnswerResponse"];
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        PaperRefView: {
            attemptId: string;
            counted?: boolean;
            /** Format: int32 */
            gradeNumber?: number;
            /** Format: date-time */
            handedInAt: string;
            maxScore?: number;
            /** Format: int32 */
            number?: number;
            /** @enum {string} */
            paperStatus?: "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
            score?: number;
        };
        PaperSectionView: {
            questions: components["schemas"]["PaperQuestionView"][];
            title: string;
        };
        PaperView: {
            alias?: string;
            attemptId: string;
            /** Format: date-time */
            detailsClearedAt?: string;
            device?: string;
            email?: string;
            /** @enum {string} */
            entry: "AUDIENCE" | "LINK";
            /** Format: int32 */
            gradeNumber?: number;
            guestId?: string;
            /** Format: date-time */
            handedInAt: string;
            /** @enum {string} */
            handInKind: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
            late?: boolean;
            /** Format: int32 */
            leaveCount?: number;
            leaves: components["schemas"]["PaperLeaveView"][];
            maxScore?: number;
            name: string;
            networkAddress?: string;
            nextAttemptId?: string;
            /** Format: int32 */
            number?: number;
            papers: components["schemas"]["PaperRefView"][];
            /** @enum {string} */
            paperStatus?: "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
            /** Format: int32 */
            pendingCount?: number;
            previousAttemptId?: string;
            /** Format: date-time */
            releasedAt?: string;
            releasedScore?: number;
            restricted?: boolean;
            roundId: string;
            roundName: string;
            score?: number;
            sections: components["schemas"]["PaperSectionView"][];
            /** Format: date-time */
            startedAt: string;
            studentId?: string;
            title: string;
            /** Format: date-time */
            voidedAt?: string;
        };
        /**
         * @description Every permission the server can grant.
         * @enum {string}
         */
        PermissionCode: "assignment:read" | "attempt:take" | "caption-source-key:manage" | "caption-source-key:read" | "caption-source:manage" | "class:join" | "class:manage" | "class:read" | "course:create" | "course:manage" | "course:preview" | "course:read" | "exam-attempt:recover" | "exam-device:read" | "exam-round:manage" | "exam-round:read" | "feedback:manage" | "live-challenge:manage" | "live-challenge:play" | "live-challenge:read" | "mail-settings:manage" | "media:read" | "media:upload" | "mistake:use" | "notification-inbox:use" | "notification:manage" | "notification:read" | "notification:read-staff" | "platform.audit:export" | "platform.audit:read" | "platform.events:replay" | "platform.maintenance:manage" | "platform.read-models:rebuild" | "platform.role-grants:manage" | "platform.seo:manage" | "practice-set:use" | "public-video:classify" | "public-video:moderate" | "question-set:manage" | "question-set:read" | "question-set:view" | "review-game:use" | "review-topic:record" | "settings:read" | "settings:write" | "translation-provider-key:manage" | "translation-provider-key:read" | "translation-provider:manage" | "user:delete" | "user:manage" | "user:read" | "user:set-password" | "video-lesson:manage" | "video-lesson:read" | "video-study:use" | "video-transcript:record";
        PermissionView: {
            code: string;
            module: string;
            /** Format: int64 */
            roleCount: number;
        };
        PictureLinkView: {
            /** Format: date-time */
            expiresAt: string;
            /** Format: int32 */
            height?: number;
            url: string;
            /** Format: int32 */
            width?: number;
        };
        PracticeAnswerRequest: {
            choiceIds?: string[];
            isKnown?: boolean;
            questionId: string;
            statementId?: string;
            typed?: string;
        };
        PracticeAnswerView: {
            /** Format: date-time */
            answeredAt: string;
            grading: components["schemas"]["PracticeGradingView"];
            id: string;
            /** @enum {string} */
            outcome: "MISSED" | "SHAKY" | "FINE";
            sentenceCard?: components["schemas"]["PracticeSentenceCardView"];
        };
        PracticeCheckRequest: {
            choiceIds?: string[];
            statementId?: string;
            typed?: string;
        };
        PracticeCheckView: {
            answer?: string;
            correctChoiceIds: string[];
            /** @enum {string} */
            mark: "CORRECT" | "PARTIAL" | "WRONG" | "SELF_CHECK";
        };
        PracticeGradingView: {
            blanks: components["schemas"]["BlankView"][];
            /** Format: int32 */
            correctCount: number;
            dictation?: components["schemas"]["DictationView"];
            /** @enum {string} */
            outcome: "MISSED" | "SHAKY" | "FINE";
            /** Format: int32 */
            score: number;
            /** Format: int32 */
            totalCount: number;
        };
        PracticeHistoryEntryView: {
            /** Format: date-time */
            answeredAt: string;
            answers: string[];
            /** Format: int32 */
            correctCount: number;
            id: string;
            /** @enum {string} */
            kind: "FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            language: string;
            /** Format: int32 */
            score: number;
            /** Format: int64 */
            segmentEndMs: number;
            /** Format: int64 */
            segmentStartMs: number;
            sentence: string;
            /** Format: int32 */
            totalCount: number;
            transcriptId?: string;
            videoId: string;
        };
        PracticeHistoryPage: {
            hasNext: boolean;
            items: components["schemas"]["PracticeHistoryEntryView"][];
            nextCursor?: string;
        };
        PracticeOutcomeView: {
            isKnown: boolean;
            questionId: string;
        };
        PracticeProgressView: {
            /** Format: int32 */
            best?: number;
            /** Format: int32 */
            lastChange?: number;
            /** Format: int32 */
            mastered: number;
            questions: components["schemas"]["QuestionProgressView"][];
            /** Format: int32 */
            total: number;
            weak: components["schemas"]["MissedQuestionView"][];
        };
        PracticeQuestionRequest: {
            content: string;
            explanation?: string;
            /** @enum {string} */
            kind?: "SINGLE" | "MULTIPLE" | "TRUE_FALSE" | "STATEMENTS" | "FILL_BLANK" | "ESSAY" | "MATCHING" | "ORDERING" | "VIDEO_FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
        };
        PracticeQuestionView: {
            content: string;
            id: string;
        };
        PracticeRunRequest: {
            answers?: components["schemas"]["PracticeAnswerRequest"][];
            clientRunId: string;
            /** @enum {string} */
            mode?: "QUIZ" | "RACE" | "FLASHCARD";
            /** Format: date-time */
            practisedAt?: string;
        };
        PracticeRunView: {
            clientRunId: string;
            outcomes: components["schemas"]["PracticeOutcomeView"][];
            practiceSetId: string;
            /** Format: date-time */
            practisedAt: string;
            /** Format: int32 */
            score?: number;
        };
        PracticeSentenceCardView: {
            cardId: string;
            created: boolean;
        };
        PracticeSetListItemView: {
            /** Format: int32 */
            bestScore?: number;
            id: string;
            /** Format: date-time */
            lastPractisedAt?: string;
            /** Format: int32 */
            mastered: number;
            /** Format: int32 */
            questionCount: number;
            subject: string;
            title: string;
            /** Format: date-time */
            updatedAt: string;
        };
        PracticeSetPage: {
            hasNext?: boolean;
            items: components["schemas"]["PracticeSetListItemView"][];
            nextCursor?: string;
        };
        PracticeSetRequest: {
            questions: components["schemas"]["PracticeQuestionRequest"][];
            subject?: string;
            text: string;
            title: string;
        };
        PracticeSetView: {
            /** Format: int32 */
            bestScore?: number;
            /** Format: date-time */
            createdAt: string;
            id: string;
            /** Format: date-time */
            lastPractisedAt?: string;
            questions: components["schemas"]["PracticeQuestionView"][];
            subject: string;
            text: string;
            title: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
        };
        PracticeSummaryView: {
            /** Format: int32 */
            mastered: number;
            /** Format: int32 */
            sets: number;
            /** Format: int32 */
            total: number;
        };
        PreviewResponse: {
            /** @enum {string} */
            audience: "LEARNER" | "INSTRUCTOR";
            /** @enum {string} */
            contentVersion: "PUBLISHED" | "DRAFT";
            /** Format: date-time */
            expiresAt: string;
            id: string;
            resourceId: string;
            resourceType: string;
            /** Format: date-time */
            startedAt: string;
        };
        PreviewTranslationRequest: {
            model?: string;
            sourceLanguage: string;
            targetLanguage: string;
            text: string;
        };
        /** @description RFC 7807 problem details plus Trellis extensions */
        Problem: {
            code: string;
            correlationId?: string;
            detail?: string;
            errors?: components["schemas"]["Violation"][];
            instance?: string;
            /** Format: int32 */
            status: number;
            title: string;
            traceId?: string;
            type: string;
        };
        /**
         * @description Every code a Problem of this server can carry.
         * @enum {string}
         */
        ProblemCode: "ACCESS_DENIED" | "ACCOUNT_DELETED" | "ACCOUNT_PROTECTED" | "ACCOUNT_READ_ONLY" | "ACTION_TOKEN_INVALID" | "ASSESSMENT_INVALID_PRECONDITION" | "ASSESSMENT_OWNER_REQUIRED" | "ASSESSMENT_VERSION_MISMATCH" | "ATTEMPT_BLOCKED" | "ATTEMPT_INVALID" | "ATTEMPT_LIMIT_REACHED" | "ATTEMPT_LINK_CLOSED" | "ATTEMPT_NOT_ALLOWED" | "ATTEMPT_NOT_FOUND" | "ATTEMPT_OVER" | "ATTEMPT_WINDOW_OVER" | "AUDIT_EXPORT_TOO_LARGE" | "AUTH_LAST_METHOD_REQUIRED" | "AUTH_METHOD_DISABLED" | "AUTH_PASSWORD_REQUIRED" | "AUTH_PROVIDER_NOT_CONFIGURED" | "AUTH_SETTINGS_CONFLICT" | "CAPTION_INVALID_PRECONDITION" | "CAPTION_POLICY_CONFLICT" | "CAPTION_RESERVATION_KEY_REUSED" | "CAPTION_RESERVATION_NOT_FOUND" | "CAPTION_USAGE_PERIOD_UNSUPPORTED" | "CLASS_ACCOUNT_REQUIRED" | "CLASS_ARCHIVED" | "CLASS_ARCHIVE_BLOCKED" | "CLASS_INVALID_PRECONDITION" | "CLASS_INVITE_NOT_FOUND" | "CLASS_INVITE_NOT_PENDING" | "CLASS_MEMBER_NOT_FOUND" | "CLASS_NOT_ARCHIVED" | "CLASS_NOT_FOUND" | "CLASS_POST_ALREADY_PUBLISHED" | "CLASS_POST_NOT_FOUND" | "CLASS_POST_NOT_PUBLISHED" | "CLASS_POST_PIN_LIMIT" | "CLASS_VERSION_MISMATCH" | "CONCURRENT_MODIFICATION" | "COURSE_INVALID_PRECONDITION" | "COURSE_INVALID_TRANSITION" | "COURSE_NOT_FOUND" | "COURSE_VERSION_MISMATCH" | "DEVICE_MONITOR_FILTER_INVALID" | "EMAIL_MANAGED_EXTERNALLY" | "EMAIL_NOT_VERIFIED" | "EMAIL_TAKEN" | "EXAM_ATTEMPT_DEVICE_MISMATCH" | "EXAM_ATTEMPT_NOT_BOUND" | "EXAM_DEVICE_IN_USE" | "EXAM_GRADE_INVALID" | "EXAM_GRADE_STALE" | "EXAM_GUEST_ATTEMPT_RUNNING" | "EXAM_GUEST_DETAILS_CLEARED" | "EXAM_GUEST_INVALID" | "EXAM_GUEST_LIMIT_REACHED" | "EXAM_LINK_NOT_FOUND" | "EXAM_RELEASE_REFUSED" | "EXAM_ROUND_ATTEMPTS_RUNNING" | "EXAM_ROUND_CLASS_ARCHIVED" | "EXAM_ROUND_CLASS_NOT_FOUND" | "EXAM_ROUND_INVALID" | "EXAM_ROUND_IN_USE" | "EXAM_ROUND_LOCKED" | "EXAM_ROUND_NOT_FOUND" | "EXAM_ROUND_NO_AUDIENCE" | "EXAM_ROUND_NO_STUDENTS" | "EXAM_ROUND_PAPERS_WAITING" | "EXAM_ROUND_PARTICIPANT_NOT_FOUND" | "EXAM_ROUND_PARTICIPANT_STATE" | "EXAM_ROUND_REASON_REQUIRED" | "EXAM_ROUND_STATE" | "EXAM_ROUND_STUDENT_UNKNOWN" | "EXAM_ROUND_WINDOW_INVALID" | "EXAM_TOO_MANY_PICTURES" | "FEATURE_DISABLED" | "FEEDBACK_INVALID_PRECONDITION" | "FEEDBACK_VERSION_MISMATCH" | "GRADEBOOK_EXPORT_TOO_LARGE" | "GRADEBOOK_FILTER_INVALID" | "GRANT_RESOURCE_NOT_FOUND" | "GRANT_SUBJECT_NOT_FOUND" | "GUIDE_KEY_INVALID" | "GUIDE_LIMIT_REACHED" | "IDEMPOTENCY_IN_PROGRESS" | "INBOX_ITEM_NOT_FOUND" | "INTERNAL_ERROR" | "INVALID_CLIENT_ADDRESS" | "INVALID_CREDENTIALS" | "INVALID_CURSOR" | "INVALID_EXPIRY" | "INVALID_GRANT_SCOPE" | "INVALID_GRANT_SUBJECT" | "INVALID_PAGE_SIZE" | "INVALID_TIME_RANGE" | "LAST_ADMIN_ACCOUNT" | "LIVE_CHALLENGE_CLASS_BUSY" | "LIVE_CHALLENGE_EXAM_IN_USE" | "LIVE_CHALLENGE_FULL" | "LIVE_CHALLENGE_INVALID" | "LIVE_CHALLENGE_NOT_FOUND" | "LIVE_CHALLENGE_NO_QUESTION" | "LIVE_CHALLENGE_OVER" | "LIVE_CHALLENGE_TAKEN_OVER" | "LIVE_CHALLENGE_UNAVAILABLE" | "LOCK_NOT_ACQUIRED" | "MAIL_HOST_NOT_ALLOWED" | "MAIL_HOST_UNRESOLVED" | "MAIL_NOT_AVAILABLE" | "MAIL_PASSWORD_REQUIRED" | "MAIL_PORT_NOT_ALLOWED" | "MAIL_SETTINGS_INVALID_PRECONDITION" | "MAIL_SETTINGS_VERSION_MISMATCH" | "MAIL_USERNAME_REQUIRED" | "MAINTENANCE_CONFLICT" | "MAINTENANCE_MODE" | "MALFORMED_REQUEST" | "MEDIA_NOT_FOUND" | "MEDIA_OWNER_REQUIRED" | "MEDIA_REF_NOT_FOUND" | "MEDIA_STORAGE_UNAVAILABLE" | "MEDIA_TOO_LARGE" | "MEDIA_TYPE_NOT_ALLOWED" | "MEDIA_UPLOAD_INCOMPLETE" | "METHOD_NOT_ALLOWED" | "MISSING_PARAMETER" | "MISTAKE_NOT_FOUND" | "MISTAKE_RETRY_CONFLICT" | "MOCK_EXAM_CLOSED" | "MOCK_EXAM_CONFLICT" | "MOCK_EXAM_EMPTY" | "MOCK_EXAM_NOT_FOUND" | "NOTIFICATION_INVALID_PRECONDITION" | "NOTIFICATION_INVALID_TRANSITION" | "NOTIFICATION_NOT_FOUND" | "NOTIFICATION_VERSION_MISMATCH" | "NOT_ACCEPTABLE" | "OAUTH_ACCOUNT_CONFLICT" | "OAUTH_EMAIL_NOT_VERIFIED" | "OAUTH_LINK_REQUIRED" | "OAUTH_LINK_TOKEN_INVALID" | "OAUTH_PROVIDER_UNAVAILABLE" | "OAUTH_REDIRECT_URI_NOT_ALLOWED" | "OAUTH_SIGN_IN_REJECTED" | "PASSWORD_CHANGE_REQUIRED" | "PASSWORD_NOT_SUPPORTED" | "PASSWORD_UNCHANGED" | "PAYLOAD_TOO_LARGE" | "PRACTICE_QUESTION_NOT_FOUND" | "PRACTICE_RUN_CONFLICT" | "PRACTICE_SENTENCE_UNKNOWN" | "PRACTICE_SET_NOT_FOUND" | "PRECONDITION_FAILED" | "PREVIEW_NOT_ACTIVE" | "PREVIEW_NOT_ALLOWED" | "PREVIEW_READ_ONLY" | "PREVIEW_SCOPE_INVALID" | "PREVIEW_SIDE_EFFECT_FORBIDDEN" | "QUESTION_BANK_ARCHIVED" | "QUESTION_BANK_NOT_FOUND" | "QUESTION_NOT_FOUND" | "QUESTION_SET_NOTHING_TO_COPY" | "QUESTION_SET_NOT_FOUND" | "QUESTION_SET_REVISION_NOT_FOUND" | "QUESTION_SET_SHARE_LIMIT" | "QUESTION_SET_SHARE_NOT_FOUND" | "QUESTION_SET_SHARE_REFUSED" | "RATE_LIMITED" | "REFRESH_TOKEN_INVALID" | "REFRESH_TOKEN_SUPERSEDED" | "RESOURCE_NOT_FOUND" | "REVIEW_ANSWER_ID_REUSED" | "REVIEW_ANSWER_NOT_FOUND" | "REVIEW_CARD_CHANGED" | "REVIEW_CARD_NOT_FOUND" | "REVIEW_CARD_VERSION_MISMATCH" | "REVIEW_GAME_NOT_FOUND" | "REVIEW_GAME_QUESTION_NOT_FOUND" | "REVIEW_INVALID_PRECONDITION" | "REVIEW_SENTENCE_KEPT" | "REVIEW_SETTINGS_VERSION_MISMATCH" | "REVIEW_SOURCE_NOT_FOUND" | "REVIEW_UNDO_REFUSED" | "ROLE_GRANT_NOT_FOUND" | "ROUTE_NOT_FOUND" | "SELF_DELETE" | "SELF_PASSWORD_SET" | "SELF_SUSPEND" | "SEO_SETTINGS_CONFLICT" | "SERVER_OVERLOADED" | "SERVICE_UNAVAILABLE" | "SESSION_REPLACED" | "TEACHING_REMOVED" | "TEACHING_START_DISABLED" | "TRANSLATION_PROVIDER_CONFLICT" | "TRANSLATION_PROVIDER_INVALID_PRECONDITION" | "TRANSLATION_PROVIDER_KEY_MISSING" | "TYPE_MISMATCH" | "UNAUTHENTICATED" | "UNSUPPORTED_MEDIA_TYPE" | "USER_ALREADY_DISABLED" | "USER_DISABLED" | "USER_NOT_DISABLED" | "VALIDATION_FAILED" | "VIDEO_ASSIGNMENT_ALL_FINISHED" | "VIDEO_ASSIGNMENT_ALREADY_GIVEN" | "VIDEO_ASSIGNMENT_CANCELLED" | "VIDEO_ASSIGNMENT_CHANGED" | "VIDEO_ASSIGNMENT_CLASS_ARCHIVED" | "VIDEO_ASSIGNMENT_CLASS_NOT_FOUND" | "VIDEO_ASSIGNMENT_EMBED_REFUSED" | "VIDEO_ASSIGNMENT_NOT_FOUND" | "VIDEO_ASSIGNMENT_NOT_OPEN" | "VIDEO_ASSIGNMENT_NOT_SAVED" | "VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND" | "VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE" | "VIDEO_ASSIGNMENT_SENTENCE_NOT_FOUND" | "VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED" | "VIDEO_ASSIGNMENT_STUDENT_FINISHED" | "VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND" | "VIDEO_ASSIGNMENT_WORD_NOT_FOUND" | "VIDEO_LEARNER_REQUIRED" | "VIDEO_LESSON_INVALID_PRECONDITION" | "VIDEO_LESSON_NOT_FOUND" | "VIDEO_LESSON_OWNER_REQUIRED" | "VIDEO_LESSON_VERSION_MISMATCH" | "VIDEO_LIBRARY_ENTRY_NOT_FOUND" | "VIDEO_NOTE_INVALID_PRECONDITION" | "VIDEO_NOTE_NOT_FOUND" | "VIDEO_NOTE_VERSION_MISMATCH" | "VIDEO_PUBLIC_NOT_FOUND" | "VIDEO_PUBLIC_SORT_RUNNING" | "VIDEO_TRANSCRIPT_DAILY_LIMIT" | "VIDEO_TRANSCRIPT_INVALID_TRANSITION" | "VIDEO_TRANSCRIPT_NOT_FOUND" | "VIDEO_TRANSCRIPT_NOT_READY" | "VIDEO_TRANSCRIPT_READINGS_LANGUAGE_UNSUPPORTED" | "VIDEO_TRANSCRIPT_READINGS_NOT_FOUND" | "VIDEO_TRANSCRIPT_RESULT_STALE" | "VIDEO_TRANSLATION_DAILY_LIMIT" | "VIDEO_TRANSLATION_NOT_FOUND" | "VIDEO_TRANSLATION_PLATFORM_LIMIT" | "VIDEO_TRANSLATION_REQUEST_NOT_FOUND" | "VIDEO_TRANSLATION_SERVER_OFF" | "VIDEO_TRANSLATION_SHARING_OFF" | "VIDEO_TRANSLATION_TOO_LONG" | "VIDEO_WORD_MEANING_FAILED" | "VIDEO_WORD_MEANING_UNAVAILABLE";
        PublicVideoFacetsView: {
            captionKind: components["schemas"]["FacetCountView"][];
            kind: components["schemas"]["FacetCountView"][];
            language: components["schemas"]["FacetCountView"][];
            length: components["schemas"]["FacetCountView"][];
            level: components["schemas"]["FacetCountView"][];
            topic: components["schemas"]["FacetCountView"][];
        };
        PublicVideoPageView: {
            facets: components["schemas"]["PublicVideoFacetsView"];
            items: components["schemas"]["PublicVideoView"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        PublicVideoSectionsView: {
            facets: components["schemas"]["PublicVideoFacetsView"];
            sections: components["schemas"]["PublicVideoSectionView"][];
            /** Format: int64 */
            total: number;
        };
        PublicVideoSectionView: {
            /** Format: int64 */
            count: number;
            items: components["schemas"]["PublicVideoView"][];
            topic: components["schemas"]["PublicVideoTopic"];
        };
        /** @enum {string} */
        PublicVideoTopic: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE" | "OTHER";
        PublicVideoView: {
            /** @enum {string} */
            captionKind: "MANUAL" | "GENERATED";
            captionKindKnown: boolean;
            channelName?: string;
            /** Format: int32 */
            durationSeconds?: number;
            /** @enum {string} */
            kind?: "TALK" | "INTERVIEW" | "NEWS" | "VLOG" | "LESSON" | "STORY" | "SONG";
            language: string;
            /** Format: int32 */
            learners: number;
            /** @enum {string} */
            lengthBand?: "SHORT" | "MEDIUM" | "LONG";
            /** @enum {string} */
            level?: "A1" | "A2" | "B1" | "B2" | "C1" | "C2";
            spokenLanguage?: string;
            title: string;
            /** @enum {string} */
            topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
            transcriptId: string;
            translateTo?: string;
            videoId: string;
        };
        QuestionBankRequest: {
            name: string;
            subject?: string;
        };
        QuestionBankView: {
            archived?: boolean;
            id: string;
            isDefault?: boolean;
            name: string;
            /** Format: int64 */
            questionCount?: number;
            subject?: string;
            /** Format: int64 */
            version?: number;
        };
        QuestionContent: {
            items?: components["schemas"]["ContentEntry"][];
            leftEntries?: components["schemas"]["ContentEntry"][];
            options?: components["schemas"]["ContentEntry"][];
            rightEntries?: components["schemas"]["ContentEntry"][];
            statements?: components["schemas"]["ContentEntry"][];
        };
        QuestionCopyRequest: {
            questionRevisionIds: string[];
            sourceQuestionSetId: string;
        };
        QuestionListItemView: {
            question: components["schemas"]["QuestionView"];
            usedInExam?: boolean;
        };
        QuestionPage: {
            hasNext?: boolean;
            items: components["schemas"]["QuestionListItemView"][];
            nextCursor?: string;
        };
        QuestionProgressView: {
            id: string;
            /** @enum {string} */
            state: "KNOWN" | "MISSED" | "NEW";
        };
        QuestionRequest: {
            answerKey?: components["schemas"]["AnswerKey"];
            bankId?: string;
            content?: components["schemas"]["QuestionContent"];
            /** @enum {string} */
            difficulty?: "EASY" | "MEDIUM" | "HARD";
            explanation?: string;
            language?: string;
            prompt: string;
            subject?: string;
            topic?: string;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        QuestionRevisionListItemView: {
            prompt: string;
            /** Format: int32 */
            revision?: number;
            revisionId: string;
            /** Format: date-time */
            savedAt: string;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        QuestionSetItemView: {
            /** Format: int32 */
            currentRevision?: number;
            points: number;
            question: components["schemas"]["QuestionView"];
        };
        QuestionSetListItemView: {
            bankId: string;
            id: string;
            /** Format: int32 */
            questionCount?: number;
            /** Format: int32 */
            revision?: number;
            subject?: string;
            title: string;
            totalPoints: number;
            /** Format: date-time */
            updatedAt: string;
        };
        QuestionSetPage: {
            hasNext?: boolean;
            items: components["schemas"]["QuestionSetListItemView"][];
            nextCursor?: string;
        };
        QuestionSetReadView: {
            accessPaths: ("OWNER" | "SHARED" | "ENROLLMENT")[];
            description?: string;
            id: string;
            ownerName?: string;
            /** Format: int32 */
            questionCount?: number;
            /** Format: date-time */
            savedAt: string;
            sections: components["schemas"]["AttemptSectionView"][];
            subject?: string;
            title: string;
            totalPoints: number;
        };
        QuestionSetRequest: {
            bankId?: string;
            description?: string;
            essayRubricLabel?: string;
            sections: components["schemas"]["Section"][];
            subject?: string;
            title: string;
        };
        QuestionSetRevisionListItemView: {
            /** Format: int32 */
            questionCount?: number;
            /** Format: int32 */
            revision?: number;
            /** Format: date-time */
            savedAt: string;
            title: string;
            totalPoints: number;
        };
        QuestionSetSectionView: {
            items: components["schemas"]["QuestionSetItemView"][];
            title: string;
        };
        QuestionSetShareRequest: {
            /** Format: email */
            email: string;
        };
        QuestionSetShareView: {
            email?: string;
            id: string;
            name: string;
            /** Format: date-time */
            sharedAt: string;
        };
        QuestionSetView: {
            bankId: string;
            description?: string;
            essayRubricLabel?: string;
            id: string;
            /** Format: int32 */
            questionCount?: number;
            /** Format: int32 */
            revision?: number;
            /** Format: date-time */
            savedAt: string;
            sections: components["schemas"]["QuestionSetSectionView"][];
            subject?: string;
            title: string;
            totalPoints: number;
        };
        QuestionView: {
            answerKey: components["schemas"]["AnswerKey"];
            bankId: string;
            content: components["schemas"]["QuestionContent"];
            /** @enum {string} */
            difficulty?: "EASY" | "MEDIUM" | "HARD";
            explanation?: string;
            id: string;
            language?: string;
            prompt: string;
            /** Format: int32 */
            revision?: number;
            revisionId: string;
            subject?: string;
            topic?: string;
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
            /** Format: date-time */
            updatedAt: string;
        };
        QueueCountsView: {
            /** Format: int32 */
            learning: number;
            /** Format: int32 */
            newCards: number;
            /** Format: int32 */
            reviews: number;
        };
        QueueLeftView: {
            /** Format: int32 */
            newCards: number;
            /** Format: int32 */
            reviews: number;
            /** Format: int32 */
            sentences: number;
        };
        QuizView: {
            name: string;
            roundId: string;
        };
        RatingPreviewView: {
            /** Format: date-time */
            dueAt: string;
            /** @enum {string} */
            rating: "AGAIN" | "HARD" | "GOOD" | "EASY";
            /** Format: int32 */
            scheduledDays: number;
        };
        ReadingLineRequest: {
            pieces: components["schemas"]["ReadingPieceRequest"][];
        };
        ReadingLineView: {
            pieces: components["schemas"]["ReadingPieceView"][];
        };
        ReadingPieceRequest: {
            readings?: components["schemas"]["ReadingsRequest"];
            text: string;
            uncertain?: boolean;
        };
        ReadingPieceView: {
            readings?: components["schemas"]["ReadingsView"];
            text: string;
            uncertain: boolean;
        };
        ReadingsRequest: {
            kana?: string;
            pinyin?: string;
            zhuyin?: string;
        };
        ReadingsView: {
            kana?: string;
            pinyin?: string;
            zhuyin?: string;
        };
        ReadUntilRequest: {
            /** Format: date-time */
            at: string;
        };
        RebuildResponse: {
            /** Format: int64 */
            processed?: number;
            readModel?: string;
        };
        RecordPracticeAnswerRequest: {
            blanks?: components["schemas"]["TypedBlankRequest"][];
            /** @enum {string} */
            context?: "SELF_STUDY" | "REVIEW" | "LESSON";
            /** @enum {string} */
            kind: "FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            language: string;
            reviewCardId?: string;
            /** Format: int64 */
            segmentEndMs: number;
            /** Format: int64 */
            segmentStartMs: number;
            /** @enum {string} */
            selfRating?: "HARD" | "OK" | "GOOD";
            sentence?: string;
            transcriptId?: string;
            translation?: string;
            typed?: string;
            videoId: string;
            videoTitle?: string;
        };
        RecordReadingResultRequest: {
            /** Format: int32 */
            engineVersion?: number;
            /** @enum {string} */
            failureCode?: "UNSUPPORTED_SCRIPT" | "OUTPUT_INVALID" | "ENGINE_ERROR";
            lines?: components["schemas"]["ReadingLineRequest"][];
            /** @enum {string} */
            outcome: "READY" | "FAILED";
        };
        RecordSortFailureRequest: {
            errorClass: string;
        };
        RecordTranscriptResultRequest: {
            /** Format: int32 */
            attempt: number;
            availableLanguages?: string[];
            /** @enum {string} */
            failureCode?: "NO_CAPTIONS" | "VIDEO_UNAVAILABLE" | "LOGIN_REQUIRED" | "LANGUAGE_UNAVAILABLE" | "UPSTREAM_BLOCKED" | "UPSTREAM_ERROR" | "RATE_LIMITED" | "TIMEOUT" | "INCOMPLETE" | "EMBED_DISABLED";
            /** @enum {string} */
            outcome: "READY" | "FAILED";
            segments?: components["schemas"]["SegmentRequest"][];
            /** @enum {string} */
            source?: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
            /** Format: date-time */
            sourcesChangedAt?: string;
            track?: components["schemas"]["TrackRequest"];
            translation?: components["schemas"]["SegmentRequest"][];
            video?: components["schemas"]["VideoInfoRequest"];
        };
        RecordTranslationResultRequest: {
            /** @enum {string} */
            failureCode?: "NOT_CONFIGURED" | "OUTPUT_INVALID" | "UPSTREAM_ERROR";
            /** @enum {string} */
            outcome: "READY" | "FAILED";
            segments?: components["schemas"]["SegmentRequest"][];
            words?: components["schemas"]["TranslationWordRequest"][];
        };
        RecordVideoGroupsRequest: {
            availability?: components["schemas"]["AvailabilityRequest"];
            detail?: components["schemas"]["SortDetailRequest"];
            /** @enum {string} */
            kind?: "TALK" | "INTERVIEW" | "NEWS" | "VLOG" | "LESSON" | "STORY" | "SONG";
            /** @enum {string} */
            level?: "A1" | "A2" | "B1" | "B2" | "C1" | "C2";
            /** @enum {string} */
            outcome?: "SORTED" | "GUESSED" | "NOT_SORTABLE" | "FAILED";
            spokenLanguage?: string;
            /** @enum {string} */
            topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
        };
        RecordVideoPositionRequest: {
            /** Format: int64 */
            positionMs: number;
        };
        RecordWordTopicRequest: {
            suggestions: ("FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE")[];
            /** @enum {string} */
            topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
        };
        RefreshRequest: {
            refreshToken: string;
        };
        RegisterRequest: {
            displayName: string;
            /** Format: email */
            email: string;
            password: string;
        };
        RejectedKeyItem: {
            /** @enum {string} */
            provider: "APIFY" | "SUPADATA";
            /** Format: int64 */
            revision: number;
        };
        ReleaseRequest: {
            papers: components["schemas"]["Paper"][];
        };
        ReleaseTranslationCharactersRequest: {
            key: string;
        };
        RemindVideoAssignmentRequest: {
            studentIds?: string[];
            text: string;
        };
        ReplayResponse: {
            eventType?: string;
            /** Format: int32 */
            replayed?: number;
        };
        ReportCaptionStatusRequest: {
            rejectedKeys?: components["schemas"]["RejectedKeyItem"][];
            rests?: components["schemas"]["CaptionRestItem"][];
        };
        ReportTranslationKeyAnsweredRequest: {
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            /** Format: int64 */
            revision: number;
        };
        ReportTranslationKeyLimitedRequest: {
            /** @enum {string} */
            limit: "RATE_LIMIT" | "NO_CREDIT" | "OVERLOADED";
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            /** Format: int64 */
            revision: number;
        };
        ReportTranslationKeyRefusedRequest: {
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            /** Format: int64 */
            revision: number;
        };
        ReportTranslationTokensRequest: {
            /** Format: int64 */
            inputTokens: number;
            /** Format: int64 */
            outputTokens: number;
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
        };
        RequestTranscriptRequest: {
            language: string;
            preferHostedCaptions?: boolean;
            translateTo?: string;
            videoId: string;
        };
        RequestTranslationRequest: {
            targetLanguage: string;
        };
        ResendVerificationRequest: {
            /** Format: email */
            email: string;
        };
        ReserveCaptionCallRequest: {
            /** Format: int64 */
            costMicros: number;
            key: string;
        };
        ReserveTranslationCharactersRequest: {
            /** Format: int64 */
            characters: number;
            key: string;
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
        };
        ResetPasswordRequest: {
            code: string;
            /** Format: email */
            email: string;
            newPassword: string;
        };
        ResultQuestionView: {
            answerKey?: components["schemas"]["AnswerKey"];
            content: components["schemas"]["QuestionContent"];
            explanation?: string;
            feedback?: string;
            /** @enum {string} */
            mark?: "RIGHT" | "PARTLY" | "WRONG" | "WAITING";
            maxPoints: number;
            points?: number;
            prompt: string;
            questionRevisionId: string;
            response?: components["schemas"]["AnswerResponse"];
            /** @enum {string} */
            type: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
        };
        ResultSectionView: {
            questions: components["schemas"]["ResultQuestionView"][];
            title: string;
        };
        RetryMistakeRequest: {
            clientRetryId: string;
            optionIds?: string[];
            text?: string;
        };
        ReviewAnswerView: {
            answer: components["schemas"]["AnswerView"];
            card: components["schemas"]["ReviewCardView"];
        };
        ReviewCardDetailView: {
            card: components["schemas"]["ReviewCardView"];
            history: components["schemas"]["ReviewHistoryView"][];
        };
        ReviewCardPage: {
            hasNext: boolean;
            items: components["schemas"]["ReviewCardView"][];
            nextCursor?: string;
        };
        ReviewCardTotalsView: {
            /** Format: int32 */
            forgetful: number;
            languages: string[];
            /** Format: int32 */
            learning: number;
            /** Format: int32 */
            mature: number;
            /** Format: int32 */
            newCards: number;
            /** Format: int32 */
            suspended: number;
            /** Format: int32 */
            total: number;
            /** Format: int32 */
            young: number;
        };
        ReviewCardView: {
            /** Format: date-time */
            buriedUntil?: string;
            /** @enum {string} */
            cardType: "WORD" | "SENTENCE";
            /** Format: date-time */
            createdAt: string;
            deck: components["schemas"]["DeckRefView"];
            /** Format: double */
            difficulty: number;
            /** Format: date-time */
            dueAt: string;
            id: string;
            language: string;
            /** Format: int32 */
            lapses: number;
            /** Format: date-time */
            lastReviewedAt?: string;
            /** Format: int32 */
            learningStep: number;
            lemma: string;
            meaning: string;
            note: string;
            /** @enum {string} */
            partOfSpeech?: "NOUN" | "VERB" | "ADJ" | "ADV";
            previews: components["schemas"]["RatingPreviewView"][];
            pronunciation: string[];
            /** Format: int32 */
            reps: number;
            /** Format: int32 */
            scheduledDays: number;
            sentence?: components["schemas"]["CardSentenceView"];
            sources: components["schemas"]["CardSourceView"][];
            /** Format: double */
            stability: number;
            /** @enum {string} */
            state: "NEW" | "LEARNING" | "REVIEW" | "RELEARNING" | "SUSPENDED";
            surface: string;
            /** @enum {string} */
            topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
            /** @enum {string} */
            topicChoice: "AUTOMATIC" | "LEARNER";
            topicSuggestions: ("FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE")[];
            /** Format: int64 */
            version: number;
        };
        ReviewDayAnswerPage: {
            hasNext: boolean;
            items: components["schemas"]["ReviewDayAnswerView"][];
            nextCursor?: string;
        };
        ReviewDayAnswerView: {
            cardId?: string;
            /** @enum {string} */
            cardType: "WORD" | "SENTENCE";
            clientReviewId: string;
            /** Format: int32 */
            durationMs: number;
            /** @enum {string} */
            rating: "AGAIN" | "HARD" | "GOOD" | "EASY";
            /** Format: date-time */
            reviewedAt: string;
            word: string;
        };
        ReviewDayView: {
            /** Format: int32 */
            answers: number;
            /** Format: date */
            day: string;
            /** Format: int32 */
            due?: number;
            /** Format: int32 */
            minutes: number;
            ratings: components["schemas"]["DayRatingsView"];
        };
        ReviewGameAskedView: {
            explanation?: string;
            options: components["schemas"]["ReviewGameOptionView"][];
            prompt: string;
        };
        ReviewGameCheckRequest: {
            choiceIds?: string[];
            statementId?: string;
            typed?: string;
        };
        ReviewGameDeckView: {
            game: components["schemas"]["ReviewGameView"];
            questions: components["schemas"]["ReviewGameQuestionView"][];
        };
        ReviewGameOptionView: {
            id: string;
            text: string;
        };
        ReviewGamePageView: {
            items: components["schemas"]["ReviewGameView"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        ReviewGameQuestionView: {
            correct: boolean;
            id: string;
            /** @enum {string} */
            kind: "SINGLE" | "MULTIPLE" | "TRUE_FALSE" | "STATEMENTS" | "FILL_BLANK" | "ESSAY" | "MATCHING" | "ORDERING" | "VIDEO_FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
            /** Format: int32 */
            number: number;
            question: components["schemas"]["ReviewGameAskedView"];
        };
        ReviewGameRunView: {
            /** Format: int32 */
            bestScore: number;
            /** Format: int32 */
            score: number;
        };
        ReviewGameView: {
            /** Format: int32 */
            bestScore?: number;
            className: string;
            formerClass: boolean;
            /** Format: int32 */
            missed: number;
            name: string;
            partial: boolean;
            /** Format: int32 */
            questions: number;
            /** Format: int32 */
            raceable: number;
            roundId: string;
        };
        ReviewHistoryView: {
            /** Format: date-time */
            dueAfter: string;
            /** Format: int32 */
            durationMs: number;
            /** @enum {string} */
            rating: "AGAIN" | "HARD" | "GOOD" | "EASY";
            /** Format: date-time */
            reviewedAt: string;
            /** Format: int32 */
            scheduledDays: number;
            /** @enum {string} */
            stateBefore: "NEW" | "LEARNING" | "REVIEW" | "RELEARNING";
            /** Format: date */
            studyDate: string;
            undone: boolean;
        };
        ReviewProgressView: {
            /** Format: int32 */
            minutesToday: number;
            /** Format: double */
            retention?: number;
            /** Format: int32 */
            streak: number;
            studiedToday: boolean;
        };
        ReviewQueueView: {
            batch: components["schemas"]["ReviewCardView"][];
            counts: components["schemas"]["QueueCountsView"];
            left: components["schemas"]["QueueLeftView"];
            /** Format: date */
            studyDay: string;
        };
        ReviewSettingsView: {
            /** Format: int32 */
            dailyGoalMinutes: number;
            /** Format: int32 */
            newPerDay: number;
            /** Format: int32 */
            reviewsPerDay: number;
            sentenceCardsAutomatic: boolean;
            /** Format: int32 */
            sentenceCardsPerDay: number;
            /** Format: int64 */
            version: number;
        };
        RevokedSessionsView: {
            /** Format: int32 */
            revokedCount: number;
        };
        RichDocument: {
            content: components["schemas"]["RichNode"][];
            type: string;
        };
        RichMark: {
            attrs?: {
                [key: string]: components["schemas"]["RichValue"];
            };
            type: string;
        };
        RichNode: {
            attrs?: {
                [key: string]: components["schemas"]["RichValue"];
            };
            content?: components["schemas"]["RichNode"][];
            marks?: components["schemas"]["RichMark"][];
            text?: string;
            type: string;
        };
        RichValue: string | number | boolean | number[];
        RoleGrantPage: {
            hasNext: boolean;
            items: components["schemas"]["RoleGrantView"][];
            nextCursor?: string;
        };
        RoleGrantRequest: {
            /** Format: date-time */
            expiresAt?: string;
            role: string;
            scopeId: string;
            scopeType: string;
            subjectId: string;
            /** @enum {string} */
            subjectType: "USER" | "SERVICE";
        };
        RoleGrantView: {
            /** Format: date-time */
            expiresAt?: string;
            /** Format: date-time */
            grantedAt: string;
            grantedBy: string;
            /** Format: int64 */
            id: number;
            role: string;
            scopeId: string;
            scopeType: string;
            subjectId: string;
            /** @enum {string} */
            subjectType: "USER" | "SERVICE";
        };
        RosterCountsView: {
            /** Format: int32 */
            completed: number;
            /** Format: int32 */
            completedLate: number;
            /** Format: int32 */
            formerMembers: number;
            /** Format: int32 */
            notStarted: number;
            /** Format: int32 */
            overdue: number;
            /** Format: int32 */
            quizMissed: number;
            /** Format: int32 */
            remindable: number;
            /** Format: int32 */
            started: number;
            /** Format: int32 */
            total: number;
        };
        RosterStudentView: {
            className?: string;
            /** Format: date-time */
            finishedAt?: string;
            formerMember: boolean;
            name?: string;
            /** @enum {string} */
            quiz?: "NONE" | "HANDED_IN" | "MISSED" | "WAITING";
            /** @enum {string} */
            status: "OVERDUE" | "NOT_STARTED" | "STARTED" | "QUIZ_MISSED" | "COMPLETED_LATE" | "COMPLETED";
            /** Format: int32 */
            stepsDone: number;
            studentId: string;
        };
        RoundAliasRequest: {
            alias?: string;
            reason?: string;
        };
        RoundClassView: {
            archived?: boolean;
            id: string;
            name: string;
        };
        RoundExamView: {
            /** Format: int32 */
            questionCount?: number;
            questionSetId: string;
            /** Format: int32 */
            revision?: number;
            title: string;
            totalPoints: number;
        };
        RoundLinkRequest: {
            enabled: boolean;
        };
        RoundLinkView: {
            code: string;
            enabled?: boolean;
        };
        RoundListItemView: {
            /** @enum {string} */
            audience: "CLASSES" | "STUDENTS" | "LINK";
            classes: components["schemas"]["RoundClassView"][];
            /** Format: date-time */
            closedAt?: string;
            /** Format: date-time */
            closesAt?: string;
            /** Format: date-time */
            createdAt: string;
            /** Format: date-time */
            dueAt?: string;
            exam: components["schemas"]["RoundExamView"];
            id: string;
            /** @enum {string} */
            mode: "EXAM" | "PRACTICE" | "HOMEWORK";
            name: string;
            /** Format: date-time */
            opensAt?: string;
            /** Format: int32 */
            participantCount?: number;
            /** Format: date-time */
            publishedAt?: string;
            /** @enum {string} */
            state: "DRAFT" | "SCHEDULED" | "OPEN" | "CLOSED" | "CANCELLED" | "ARCHIVED";
            /** Format: int64 */
            version?: number;
        };
        RoundPage: {
            hasNext?: boolean;
            items: components["schemas"]["RoundListItemView"][];
            nextCursor?: string;
        };
        RoundParticipantCountsView: {
            /** Format: int32 */
            releasable: number;
            /** Format: int32 */
            remindable: number;
            /** Format: int32 */
            total: number;
        };
        RoundParticipantPage: {
            hasNext?: boolean;
            items: components["schemas"]["RoundParticipantView"][];
            nextCursor?: string;
        };
        RoundParticipantsView: {
            items: components["schemas"]["RoundParticipantView"][];
        };
        RoundParticipantView: {
            alias?: string;
            attemptId?: string;
            classIds: string[];
            /** Format: date-time */
            detailsClearedAt?: string;
            email?: string;
            /** @enum {string} */
            entry: "AUDIENCE" | "LINK";
            /** Format: int32 */
            gradeNumber?: number;
            guestId?: string;
            /** Format: date-time */
            handedInAt?: string;
            /** @enum {string} */
            handInKind?: "STUDENT" | "CLOCK" | "LEAVE_LIMIT" | "TEACHER_CLOSED";
            late?: boolean;
            maxScore?: number;
            name: string;
            openAttemptId?: string;
            /** @enum {string} */
            paperStatus?: "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
            reachable?: boolean;
            /** Format: date-time */
            releasedAt?: string;
            runningAttemptId?: string;
            score?: number;
            /** Format: date-time */
            startedAt?: string;
            /** @enum {string} */
            status: "NOT_STARTED" | "IN_PROGRESS" | "HANDED_IN" | "ABSENT" | "RESTRICTED";
            studentId?: string;
            /** Format: date-time */
            voidedAt?: string;
        };
        RoundReasonRequest: {
            reason?: string;
        };
        RoundReleaseRules: {
            /** @enum {string} */
            answers?: "NEVER" | "FINAL" | "CLOSED" | "THRESHOLD";
            /** @enum {string} */
            explanations?: "NEVER" | "FINAL" | "CLOSED" | "THRESHOLD";
            /** @enum {string} */
            marks?: "NEVER" | "FINAL" | "CLOSED" | "THRESHOLD";
            /** @enum {string} */
            responses?: "NEVER" | "FINAL" | "CLOSED" | "THRESHOLD";
            /** @enum {string} */
            score?: "NEVER" | "FINAL" | "CLOSED" | "THRESHOLD";
        };
        RoundReminderRequest: {
            guestIds?: string[];
            studentIds?: string[];
            text?: string;
        };
        RoundReminderView: {
            id: string;
            /** Format: int32 */
            recipientCount?: number;
            /** Format: date-time */
            sentAt: string;
            text: string;
        };
        RoundRestrictionRequest: {
            guestIds?: string[];
            reason?: string;
            studentIds?: string[];
        };
        RoundSettingsRequest: {
            /** @enum {string} */
            audience: "CLASSES" | "STUDENTS" | "LINK";
            classIds?: string[];
            /** Format: date-time */
            closesAt?: string;
            /** Format: date-time */
            dueAt?: string;
            durationMinutes?: number;
            hideIncorrectAnswers?: boolean;
            instructions?: components["schemas"]["RichDocument"];
            /** @enum {string} */
            latePolicy: "REJECT" | "UNTIL_CLOSE";
            leaveLimit?: number;
            maxAttempts?: number;
            /** @enum {string} */
            mode: "EXAM" | "PRACTICE" | "HOMEWORK";
            name: string;
            notice?: components["schemas"]["RichDocument"];
            /** Format: date-time */
            opensAt?: string;
            paperHeader?: string;
            release: components["schemas"]["RoundReleaseRules"];
            releaseAtHandIn?: boolean;
            requireFullScreen?: boolean;
            shuffleOptions?: boolean;
            shuffleQuestions?: boolean;
            /** @enum {string} */
            statementScoring?: "ALL_OR_NOTHING" | "PARTIAL";
            studentIds?: string[];
            threshold?: number;
        };
        RoundSettingsView: {
            /** @enum {string} */
            audience: "CLASSES" | "STUDENTS" | "LINK";
            classIds: string[];
            /** Format: date-time */
            closesAt?: string;
            /** Format: date-time */
            dueAt?: string;
            /** Format: int32 */
            durationMinutes?: number;
            hideIncorrectAnswers?: boolean;
            instructions: components["schemas"]["RichDocument"];
            /** @enum {string} */
            latePolicy: "REJECT" | "UNTIL_CLOSE";
            /** Format: int32 */
            leaveLimit?: number;
            /** Format: int32 */
            maxAttempts?: number;
            /** @enum {string} */
            mode: "EXAM" | "PRACTICE" | "HOMEWORK";
            name: string;
            notice: components["schemas"]["RichDocument"];
            /** Format: date-time */
            opensAt?: string;
            paperHeader?: string;
            release: components["schemas"]["RoundReleaseRules"];
            releaseAtHandIn?: boolean;
            requireFullScreen?: boolean;
            shuffleOptions?: boolean;
            shuffleQuestions?: boolean;
            /** @enum {string} */
            statementScoring: "ALL_OR_NOTHING" | "PARTIAL";
            studentIds: string[];
            threshold: number;
        };
        RoundView: {
            classes: components["schemas"]["RoundClassView"][];
            /** Format: date-time */
            closedAt?: string;
            /** Format: date-time */
            createdAt: string;
            exam: components["schemas"]["RoundExamView"];
            id: string;
            /** Format: int32 */
            participantCount?: number;
            /** Format: date-time */
            publishedAt?: string;
            reminders: components["schemas"]["RoundReminderView"][];
            settings: components["schemas"]["RoundSettingsView"];
            /** Format: int32 */
            startedCount?: number;
            /** @enum {string} */
            state: "DRAFT" | "SCHEDULED" | "OPEN" | "CLOSED" | "CANCELLED" | "ARCHIVED";
            /** Format: int32 */
            takingCount?: number;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version?: number;
        };
        SaveCaptionPolicyRequest: {
            /** Format: int32 */
            dailyRequestsPerUser?: number;
            sources: components["schemas"]["CaptionSourceItem"][];
        };
        SavedAnswerView: {
            questionRevisionId: string;
            response: components["schemas"]["AnswerResponse"];
            /** Format: date-time */
            savedAt: string;
            /** Format: int64 */
            version?: number;
        };
        SavedSentenceView: {
            answered: boolean;
            cardId: string;
            /** Format: int64 */
            endMs: number;
            sentence: string;
            /** Format: int64 */
            startMs: number;
            translation: string;
        };
        SavedWordView: {
            cardId: string;
            /** Format: int64 */
            endMs: number;
            lemma: string;
            meaning: string;
            pronunciation: string[];
            sentence: string;
            sourceId: string;
            /** Format: int64 */
            startMs: number;
            surface: string;
        };
        SaveProviderKeyRequest: {
            key: string;
        };
        SaveReviewGameRunRequest: {
            answers: components["schemas"]["Answer"][];
            clientRunId: string;
        };
        SaveSentenceRequest: {
            /** Format: int64 */
            endMs: number;
            language: string;
            sentence: string;
            spokenInVideo?: boolean;
            /** Format: int64 */
            startMs: number;
            transcriptId?: string;
            translation?: string;
            videoId: string;
            videoTitle?: string;
        };
        SaveTranslationKeyRequest: {
            key: string;
        };
        SaveTranslationProvidersRequest: {
            /** Format: int32 */
            dailyRequestsPerUser?: number;
            /** Format: int32 */
            dailyRequestsTotal?: number;
            /** Format: int32 */
            maxTranscriptChars?: number;
            providers: components["schemas"]["TranslationProviderItem"][];
            routing?: components["schemas"]["TranslationRouting"];
        };
        SaveTranslationRequest: {
            /** @enum {string} */
            engine: "BROWSER_ON_DEVICE" | "SERVER_MACHINE";
            segments: components["schemas"]["SegmentRequest"][];
        };
        SaveWordRequest: {
            language: string;
            meaning?: string;
            /** @enum {string} */
            partOfSpeech?: "NOUN" | "VERB" | "ADJ" | "ADV";
            pronunciation?: string[];
            source: components["schemas"]["Source"];
            surface: string;
        };
        ScoreRequest: {
            /** Format: double */
            score: number;
            value: string;
        };
        Section: {
            items: components["schemas"]["Item"][];
            title?: string;
        };
        SecurityEventPage: {
            hasNext: boolean;
            items: components["schemas"]["SecurityEventView"][];
            nextCursor?: string;
        };
        SecurityEventView: {
            action: string;
            actorId: string;
            actorType: string;
            correlationId: string;
            errorCode?: string;
            id: string;
            /** Format: date-time */
            occurredAt: string;
            outcome: string;
        };
        Segment: {
            /** Format: int64 */
            endMs: number;
            /** Format: int64 */
            startMs: number;
            text: string;
        };
        SegmentRequest: {
            /** Format: int64 */
            endMs: number;
            /** Format: int64 */
            startMs: number;
            text: string;
        };
        SendFeedbackRequest: {
            /** @enum {string} */
            kind: "PROBLEM" | "IDEA" | "OTHER";
            message: string;
            pagePath?: string;
            uiLanguage: string;
        };
        SentenceFiguresView: {
            /** Format: int32 */
            cueIndex: number;
            /** Format: double */
            dictationAverage?: number;
            /** Format: int32 */
            hard: number;
            /** Format: int32 */
            practised: number;
            /** Format: int32 */
            weak: number;
        };
        SentenceProgressView: {
            /** Format: int32 */
            cueIndex: number;
            /** Format: int32 */
            dictationBest?: number;
            /** Format: int32 */
            dictationTries: number;
            /** @enum {string} */
            selfRating?: "HARD" | "OK" | "GOOD";
            /** Format: int32 */
            shadowTries: number;
            watched: boolean;
        };
        SeoLocalesBody: {
            en: components["schemas"]["SeoLocaleTextBody"];
            vi: components["schemas"]["SeoLocaleTextBody"];
            zh: components["schemas"]["SeoLocaleTextBody"];
        };
        SeoLocaleTextBody: {
            description: string;
            title: string;
        };
        SeoMetaTag: {
            /** @enum {string} */
            attribute: "NAME" | "PROPERTY";
            content: string;
            key: string;
        };
        SeoSettingsView: {
            bingSiteVerification: string;
            defaultShareImageUrl: string;
            extraMetaTags: components["schemas"]["SeoMetaTag"][];
            googleSiteVerification: string;
            indexingAllowed: boolean;
            locales: components["schemas"]["SeoLocalesBody"];
            /** Format: date-time */
            updatedAt: string;
            updatedBy?: string;
            /** Format: int64 */
            version: number;
        };
        SeoView: {
            bingSiteVerification: string;
            defaultShareImageUrl: string;
            extraMetaTags: components["schemas"]["SeoMetaTag"][];
            googleSiteVerification: string;
            indexingAllowed: boolean;
            locales: components["schemas"]["SeoLocalesBody"];
        };
        SetCardTopicRequest: {
            cardIds: string[];
            /** @enum {string} */
            topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
        };
        SetGuidePreferenceRequest: {
            enabled: boolean;
        };
        SettleCaptionCallRequest: {
            /** Format: int64 */
            costMicros: number;
            /** Format: int64 */
            durationMs: number;
            /** @enum {string} */
            outcome: "SUCCEEDED" | "NO_CAPTIONS" | "BLOCKED" | "RATE_LIMITED" | "TIMEOUT" | "FAILED";
        };
        SettleTranslationCharactersRequest: {
            /** Format: int64 */
            characters: number;
            key: string;
        };
        SetUserPasswordRequest: {
            newPassword: string;
            reason: string;
        };
        SetVideoVisibilityRequest: {
            hidden: boolean;
            reason?: string;
        };
        SharedQuestionSetPageView: {
            items: components["schemas"]["SharedQuestionSetView"][];
            /** Format: int32 */
            page?: number;
            /** Format: int32 */
            size?: number;
            subjects: string[];
            /** Format: int64 */
            total?: number;
        };
        SharedQuestionSetView: {
            accessPaths: ("OWNER" | "SHARED" | "ENROLLMENT")[];
            id: string;
            ownerName?: string;
            /** Format: int32 */
            questionCount?: number;
            /** Format: date-time */
            sharedAt: string;
            subject?: string;
            title: string;
            totalPoints: number;
            /** Format: date-time */
            updatedAt: string;
        };
        SortDetail: {
            /** Format: int32 */
            characters?: number;
            errorClass?: string;
            /** Format: double */
            kindMargin?: number;
            kinds?: components["schemas"]["SortScore"][];
            titleOnly?: boolean;
            /** Format: double */
            topicMargin?: number;
            topics?: components["schemas"]["SortScore"][];
        };
        SortDetailRequest: {
            /** Format: int32 */
            characters?: number;
            errorClass?: string;
            /** Format: double */
            kindMargin?: number;
            kinds?: components["schemas"]["ScoreRequest"][];
            titleOnly?: boolean;
            /** Format: double */
            topicMargin?: number;
            topics?: components["schemas"]["ScoreRequest"][];
        };
        SortScore: {
            /** Format: double */
            score?: number;
            value?: string;
        };
        Source: {
            /** Format: int64 */
            endMs: number;
            sentence: string;
            /** Format: int64 */
            startMs: number;
            transcriptId?: string;
            videoId: string;
        };
        SourceCountView: {
            /** Format: int64 */
            fixed: number;
            /** Format: int64 */
            open: number;
            /** @enum {string} */
            source: "EXAM" | "VIDEO" | "OWN_SET";
        };
        StartMockExamRequest: {
            clientAttemptId: string;
            onlyWrong?: boolean;
            /** Format: int32 */
            questionCount?: number;
            retryOf?: string;
            shuffle?: boolean;
            /** Format: int32 */
            timeLimitMinutes?: number;
        };
        StartPreviewRequest: {
            /** @enum {string} */
            audience: "LEARNER" | "INSTRUCTOR";
            /** @enum {string} */
            contentVersion?: "PUBLISHED" | "DRAFT";
            resourceId: string;
            resourceType: string;
        };
        StatementAnswer: {
            statementId?: string;
            statementIsTrue?: boolean;
        };
        StatementValue: {
            statementId?: string;
            value?: boolean;
        };
        TeacherClass: {
            classId: string;
            name: string;
            /** Format: int32 */
            students?: number;
            /** Format: int64 */
            toGrade?: number;
        };
        TeacherClassesBlock: {
            items: components["schemas"]["TeacherClass"][];
            /** Format: int64 */
            students?: number;
            /** Format: int64 */
            total?: number;
        };
        TeacherHomeView: {
            classes: components["schemas"]["HomeBlockTeacherClassesBlock"];
            lessons: components["schemas"]["HomeBlockTeacherLessonsBlock"];
            rounds: components["schemas"]["HomeBlockTeacherRoundsBlock"];
        };
        TeacherLessonsBlock: {
            items: components["schemas"]["HomeLesson"][];
            /** Format: int64 */
            overdueStudents?: number;
            /** Format: int64 */
            running?: number;
        };
        TeacherRoundsBlock: {
            items: components["schemas"]["HomeRound"][];
            /** Format: int64 */
            live?: number;
            /** Format: int64 */
            toGrade?: number;
            /** Format: int64 */
            total?: number;
        };
        TemporaryPasswordRequest: {
            currentPassword: string;
            /** Format: email */
            email: string;
            newPassword: string;
        };
        TestTranslationProviderRequest: {
            model?: string;
        };
        TokenView: {
            /** @enum {string} */
            state: "CORRECT" | "WRONG" | "MISSING" | "EXTRA" | "UNCHECKED" | "ACCENT";
            text: string;
        };
        TopicsView: {
            topics: components["schemas"]["TopicView"][];
            /** Format: int32 */
            unsorted: number;
        };
        TopicView: {
            /** Format: int32 */
            count: number;
            /** Format: int32 */
            known: number;
            languages: string[];
            /** Format: date-time */
            latestAt: string;
            /** Format: int32 */
            today: number;
            /** @enum {string} */
            topic: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
        };
        Track: {
            /** @enum {string} */
            kind: "MANUAL" | "GENERATED";
            kindKnown: boolean;
            sourceLanguage: string;
        };
        TrackRequest: {
            /** @enum {string} */
            kind: "MANUAL" | "GENERATED";
            kindKnown?: boolean;
            sourceLanguage: string;
        };
        TranscriptReadingView: {
            /** Format: int32 */
            engineVersion?: number;
            /** @enum {string} */
            failureCode?: "UNSUPPORTED_SCRIPT" | "OUTPUT_INVALID" | "ENGINE_ERROR";
            lines: components["schemas"]["ReadingLineView"][];
            /** @enum {string} */
            status: "PENDING" | "READY" | "FAILED";
            transcriptId: string;
        };
        TranscriptView: {
            availableLanguages: string[];
            availableTranslations: string[];
            /** Format: date-time */
            completedAt?: string;
            /** @enum {string} */
            failureCode?: "NO_CAPTIONS" | "VIDEO_UNAVAILABLE" | "LOGIN_REQUIRED" | "LANGUAGE_UNAVAILABLE" | "UPSTREAM_BLOCKED" | "UPSTREAM_ERROR" | "RATE_LIMITED" | "TIMEOUT" | "INCOMPLETE" | "EMBED_DISABLED";
            fallbackTranscriptId?: string;
            id: string;
            language: string;
            /** Format: date-time */
            requestedAt: string;
            segments: components["schemas"]["Segment"][];
            /** @enum {string} */
            status: "PENDING" | "READY" | "FAILED";
            track?: components["schemas"]["Track"];
            translateTo?: string;
            translation: components["schemas"]["Segment"][];
            video?: components["schemas"]["VideoInfo"];
            videoId: string;
        };
        TranslationBookingClosedView: {
            applied: boolean;
        };
        TranslationPreviewView: {
            /** Format: int32 */
            characters: number;
            lines: string[];
            /** Format: int64 */
            millis: number;
            /** @enum {string} */
            outcome: "OK" | "KEY_REFUSED" | "QUOTA_EXHAUSTED" | "MODEL_UNKNOWN" | "UNREACHABLE" | "FAILED" | "CAP_REACHED";
        };
        TranslationProviderChangePage: {
            hasNext: boolean;
            items: components["schemas"]["TranslationProviderChangeSetView"][];
            nextCursor?: string;
        };
        TranslationProviderChangeSetView: {
            /** Format: date-time */
            at: string;
            author?: string;
            changes: components["schemas"]["TranslationProviderChangeView"][];
            id: string;
        };
        TranslationProviderChangeView: {
            /** @enum {string} */
            kind: "ENABLED" | "DISABLED" | "MOVED" | "MODEL" | "LIMITS" | "CHARACTER_LIMIT" | "ROUTING" | "KEY_SAVED" | "KEY_REMOVED";
            /** @enum {string} */
            provider?: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
        };
        TranslationProviderItem: {
            enabled: boolean;
            model: string;
            /** Format: int64 */
            monthlyCharLimit?: number;
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
        };
        TranslationProvidersView: {
            available: boolean;
            /** Format: int32 */
            dailyRequestsPerUser: number;
            /** Format: int32 */
            dailyRequestsTotal: number;
            /** Format: int32 */
            maxTranscriptChars: number;
            providers: components["schemas"]["TranslationProviderView"][];
            /** Format: int32 */
            requestsToday: number;
            routing: components["schemas"]["TranslationRouting"];
            /** Format: int64 */
            version: number;
        };
        TranslationProviderTestView: {
            /** @enum {string} */
            outcome: "OK" | "KEY_REFUSED" | "QUOTA_EXHAUSTED" | "MODEL_UNKNOWN" | "UNREACHABLE" | "FAILED" | "CAP_REACHED";
        };
        TranslationProviderView: {
            capReached: boolean;
            /** Format: int64 */
            charactersReserved: number;
            /** Format: int64 */
            charactersThisMonth: number;
            defaultModel: string;
            enabled: boolean;
            /** Format: int64 */
            inputTokensToday: number;
            lastFour?: string;
            /** @enum {string} */
            limit?: "RATE_LIMIT" | "NO_CREDIT" | "OVERLOADED";
            /** Format: date-time */
            limitedAt?: string;
            model: string;
            /** Format: int64 */
            monthlyCharLimit?: number;
            /** Format: int64 */
            outputTokensToday: number;
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            rejected: boolean;
            /** Format: date-time */
            savedAt?: string;
            savedBy?: string;
        };
        TranslationRequestView: {
            /** @enum {string} */
            failureCode?: "NOT_CONFIGURED" | "OUTPUT_INVALID" | "UPSTREAM_ERROR";
            /** Format: date-time */
            retryAt?: string;
            /** @enum {string} */
            status: "PENDING" | "READY" | "FAILED";
            targetLanguage: string;
            transcriptId: string;
        };
        TranslationReservationView: {
            granted: boolean;
        };
        TranslationRouting: {
            /** @enum {string} */
            onDevice: "ON_DEVICE_THEN_SERVER" | "ON_DEVICE_ONLY" | "SERVER_ONLY";
            /** @enum {string} */
            otherBrowsers: "SERVER" | "OFF";
            shareBrowserTranslations: boolean;
        };
        TranslationView: {
            /** Format: date-time */
            createdAt: string;
            /** @enum {string} */
            engine: "BROWSER_ON_DEVICE" | "SERVER_MACHINE";
            segments: components["schemas"]["Segment"][];
            targetLanguage: string;
            transcriptId: string;
            words: components["schemas"]["TranslationWordView"][];
        };
        TranslationWordRequest: {
            /** Format: int32 */
            lineIndex: number;
            meaning: string;
            word: string;
        };
        TranslationWordView: {
            /** Format: int32 */
            lineIndex: number;
            meaning: string;
            word: string;
        };
        TypedAnswerCheckView: {
            /** @enum {string} */
            result: "RIGHT" | "NEAR" | "WRONG";
        };
        TypedBlankRequest: {
            /** Format: int32 */
            end: number;
            /** Format: int32 */
            start: number;
            typed: string;
        };
        UnreadCountView: {
            /** Format: int32 */
            count: number;
            hasMore: boolean;
        };
        UpdateAuthMethodSettingsRequest: {
            /** Format: int64 */
            expectedRevision: number;
            google: boolean;
            password: boolean;
            reason: string;
            selfTeaching?: boolean;
        };
        UpdateMaintenanceRequest: {
            enabled: boolean;
            /** Format: int64 */
            expectedVersion: number;
            message: string;
            title: string;
        };
        UpdateReviewCardRequest: {
            meaning: string;
            note?: string;
        };
        UpdateReviewSettingsRequest: {
            /** Format: int32 */
            dailyGoalMinutes?: number;
            sentenceCardsAutomatic: boolean;
            /** Format: int32 */
            sentenceCardsPerDay: number;
        };
        UpdateRoundRequest: {
            reason?: string;
            settings: components["schemas"]["RoundSettingsRequest"];
        };
        UpdateSeoSettingsRequest: {
            bingSiteVerification: string;
            defaultShareImageUrl: string;
            /** Format: int64 */
            expectedVersion: number;
            extraMetaTags: components["schemas"]["SeoMetaTag"][];
            googleSiteVerification: string;
            indexingAllowed: boolean;
            locales: components["schemas"]["SeoLocalesBody"];
        };
        UpdateUserRequest: {
            displayName?: string;
            /** Format: email */
            email?: string;
        };
        UpdateVideoLearnerSettingsRequest: {
            timeZone: string;
        };
        UserAdminReasonRequest: {
            reason: string;
        };
        VideoAssignmentDetailView: {
            content: components["schemas"]["LessonContentView"];
            reminders: components["schemas"]["AssignmentReminderView"][];
            rosterCounts: components["schemas"]["RosterCountsView"];
            sentences: components["schemas"]["SentenceFiguresView"][];
            summary: components["schemas"]["VideoAssignmentView"];
            weakCueIndexes: number[];
        };
        VideoAssignmentPage: {
            hasNext?: boolean;
            items: components["schemas"]["VideoAssignmentView"][];
            nextCursor?: string;
        };
        VideoAssignmentView: {
            /** Format: date-time */
            cancelledAt?: string;
            classes: components["schemas"]["AssignmentClassView"][];
            /** Format: int32 */
            completed: number;
            /** Format: int32 */
            completionRate?: number;
            /** Format: date-time */
            dueAt: string;
            id: string;
            lessonId: string;
            /** Format: date-time */
            opensAt: string;
            /** Format: int32 */
            overdue: number;
            quiz?: components["schemas"]["QuizView"];
            /** Format: int32 */
            started: number;
            steps: ("WATCH" | "SHADOW" | "DICTATION")[];
            /** Format: int32 */
            students: number;
            title: string;
        };
        VideoGroupsView: {
            /** @enum {string} */
            kind?: "TALK" | "INTERVIEW" | "NEWS" | "VLOG" | "LESSON" | "STORY" | "SONG";
            /** @enum {string} */
            level?: "A1" | "A2" | "B1" | "B2" | "C1" | "C2";
            /** @enum {string} */
            topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
            videoId: string;
        };
        VideoInfo: {
            channelName?: string;
            title?: string;
        };
        VideoInfoRequest: {
            ageRestricted?: boolean;
            channelName?: string;
            /** Format: int32 */
            durationSeconds?: number;
            embeddable?: boolean;
            /** @enum {string} */
            privacy?: "PUBLIC" | "UNLISTED" | "PRIVATE";
            title?: string;
        };
        VideoLearnerView: {
            learnerId: string;
            serverTranslation: boolean;
            timeZone: string;
        };
        VideoLessonCardView: {
            channelName: string;
            current?: components["schemas"]["VideoLessonCurrentView"];
            /** Format: int32 */
            durationSeconds: number;
            embedRefused: boolean;
            figures: components["schemas"]["VideoLessonFiguresView"];
            hasDraft: boolean;
            id: string;
            /** Format: int32 */
            keySentenceCount: number;
            language: string;
            /** Format: int32 */
            overdue: number;
            /** @enum {string} */
            status: "DRAFT" | "UNASSIGNED" | "ACTIVE" | "ENDED";
            title: string;
            videoId: string;
            /** Format: int32 */
            wordCount: number;
        };
        VideoLessonCurrentView: {
            classes: components["schemas"]["AssignmentClassView"][];
            /** Format: date-time */
            dueAt: string;
            id: string;
            /** Format: date-time */
            opensAt: string;
        };
        VideoLessonFiguresView: {
            /** Format: int32 */
            assignments: number;
            /** Format: int32 */
            completed: number;
            /** Format: int32 */
            completionRate?: number;
            /** Format: int32 */
            students: number;
        };
        VideoLessonPage: {
            hasNext: boolean;
            items: components["schemas"]["VideoLessonCardView"][];
            nextCursor?: string;
        };
        VideoLessonTotalsView: {
            /** Format: int32 */
            active: number;
            /** Format: int32 */
            completionRate?: number;
            languages: string[];
            /** Format: int32 */
            lessons: number;
            /** Format: int32 */
            overdue: number;
        };
        VideoLessonView: {
            /** Format: date-time */
            createdAt: string;
            draft?: components["schemas"]["LessonContentView"];
            /** Format: date-time */
            draftSavedAt?: string;
            embedRefused: boolean;
            id: string;
            /** Format: int32 */
            revision: number;
            saved?: components["schemas"]["LessonContentView"];
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
        };
        VideoNotePage: {
            hasNext: boolean;
            items: components["schemas"]["VideoNoteView"][];
            nextCursor?: string;
        };
        VideoNoteRequest: {
            /** Format: int64 */
            atMs: number;
            body: string;
        };
        VideoNoteView: {
            /** Format: int64 */
            atMs: number;
            body: string;
            /** Format: date-time */
            createdAt: string;
            id: string;
            /** Format: date-time */
            updatedAt: string;
            /** Format: int64 */
            version: number;
            videoId: string;
        };
        VideoReviewPageView: {
            items: components["schemas"]["PublicVideoView"][];
            /** Format: int32 */
            page: number;
            /** Format: int32 */
            size: number;
            /** Format: int64 */
            total: number;
        };
        VideoSavedView: {
            sentences: components["schemas"]["SavedSentenceView"][];
            words: components["schemas"]["SavedWordView"][];
        };
        VideoSortingListView: {
            items: components["schemas"]["VideoSortingView"][];
        };
        VideoSortingView: {
            detail?: components["schemas"]["SortDetail"];
            isSorting: boolean;
            /** @enum {string} */
            kindChoice: "AUTOMATIC" | "ADMIN";
            /** @enum {string} */
            outcome?: "SORTED" | "GUESSED" | "NOT_SORTABLE" | "FAILED";
            /** Format: date-time */
            sortedAt?: string;
            /** @enum {string} */
            topicChoice: "AUTOMATIC" | "ADMIN";
            videoId: string;
        };
        VideoVisibilityView: {
            /** Format: date-time */
            changedAt: string;
            hidden: boolean;
            reason?: string;
            videoId: string;
        };
        Violation: {
            code: string;
            field: string;
            message: string;
        };
        WordMeaningView: {
            cardPronunciation: string[];
            explanation: string;
            meaning: string;
            pronunciation: string;
            reading: string;
            /** @enum {string} */
            wordClass: "NOUN" | "VERB" | "ADJ" | "ADV" | "PRONOUN" | "PREPOSITION" | "CONJUNCTION" | "PARTICLE" | "INTERJECTION" | "DETERMINER" | "NUMERAL" | "OTHER";
        };
        WordTopicResultView: {
            applied: boolean;
        };
        WorkerProviderKeyView: {
            key: string;
            /** @enum {string} */
            provider: "APIFY" | "SUPADATA";
            revision: string;
        };
        WorkerTranslationProviderView: {
            key: string;
            limited: boolean;
            model: string;
            /** @enum {string} */
            provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            revision: string;
        };
    };
    responses: never;
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    listFeedback: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                kind?: "PROBLEM" | "IDEA" | "OTHER";
                q?: string;
                state?: "NEW" | "SEEN" | "DONE";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminFeedbackPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    changeFeedbackState: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ChangeFeedbackStateRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminFeedbackView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMailSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MailSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveMailSettings: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MailSettingsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MailSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    testMailSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MailSettingsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MailTestResult"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getAuthMethods: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminAuthMethodSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateAuthMethods: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateAuthMethodSettingsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminAuthMethodSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    list_1: {
        parameters: {
            query?: {
                after?: string;
                createdFrom?: string;
                createdTo?: string;
                first?: number;
                lastSignInFrom?: string;
                lastSignInTo?: string;
                neverSignedIn?: boolean;
                q?: string;
                role?: string;
                status?: "PENDING_VERIFICATION" | "ACTIVE" | "DISABLED";
                type?: "USER" | "SERVICE";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    get: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    delete: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["DeletedUserView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    update: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateUserRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    setPassword: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SetUserPasswordRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    restore: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserAdminReasonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    sessions: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserSessionPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    revokeSession: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path: {
                id: number;
                sessionId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserAdminReasonRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    revokeSessions: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserAdminReasonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RevokedSessionsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    suspend: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UserAdminReasonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AdminUserDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    chooseVideoGroups: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ChooseVideoGroupsRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    resortVideo: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description Accepted */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    setVideoVisibility: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SetVideoVisibilityRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoVisibilityView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listHiddenVideos: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["HiddenVideoPageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listVideosToReview: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoReviewPageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listVideoSorting: {
        parameters: {
            query: {
                videoIds: string[];
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoSortingListView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    appConfig: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AppConfig"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    forgotPassword: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ForgotPasswordRequest"];
            };
        };
        responses: {
            /** @description Accepted */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    login: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LoginRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthTokens"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    logout: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LogoutRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthenticatedUser"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    oauthAuthorization: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["OAuthAuthorizationRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthorizationRedirect"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    oauthLink: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["OAuthLinkRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthTokens"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    oauthSignIn: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["OAuthSignInRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthTokens"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    refresh: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RefreshRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthTokens"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    register: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RegisterRequest"];
            };
        };
        responses: {
            /** @description Accepted */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    resendVerification: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ResendVerificationRequest"];
            };
        };
        responses: {
            /** @description Accepted */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    resetPassword: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ResetPasswordRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    temporaryPassword: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["TemporaryPasswordRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuthTokens"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    verifyEmail: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ActionTokenRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    acceptInvite: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["InviteAcceptRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyClassListItemView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createClassPosts: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ClassPostsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getClassPost: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    editClassPost: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ClassPostRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    deleteClassPost: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    pinClassPost: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    unpinClassPost: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    publishClassPost: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listClasses: {
        parameters: {
            query?: {
                after?: string;
                archived?: boolean;
                first?: number;
                q?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createClass: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ClassRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getTeachingClass: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    editClass: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ClassRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    archiveClass: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listInvites: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassInvitePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createInvite: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassInviteView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    revokeInvite: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                inviteId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassInviteView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMembers: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                includeRemoved?: boolean;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassMemberPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeMember: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                studentId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listClassPosts: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                state?: "DRAFT" | "PUBLISHED";
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassPostPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    restoreClass: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listCourses: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                query?: string;
                status?: "DRAFT" | "ACTIVE" | "ARCHIVED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CoursePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createCourse: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CourseDetailsRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CourseView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getCourse: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CourseView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateCourse: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CourseDetailsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CourseView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    activateCourse: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CourseView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    archiveCourse: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CourseView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getExamAttempt: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PaperView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recoverExamAttempt: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundReasonRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listExamAttemptGrades: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GradeHistoryView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    gradeExamAttempt: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GradeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PaperView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listExamDeviceEvents: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                from?: string;
                kind?: "DEVICE_IN_USE" | "MISMATCH" | "SESSION_REBOUND" | "RECOVERY_GRANTED" | "RECOVERED";
                person?: string;
                round?: string;
                roundId?: string;
                to?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["DeviceEventPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listExamDeviceLocks: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                person?: string;
                round?: string;
                roundId?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ExamLockPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listExamRounds: {
        parameters: {
            query?: {
                after?: string;
                classId?: string;
                first?: number;
                q?: string;
                questionSetId?: string;
                state?: "DRAFT" | "SCHEDULED" | "OPEN" | "CLOSED" | "CANCELLED" | "ARCHIVED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createExamRound: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CreateRoundRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getExamRound: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateExamRound: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateRoundRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    archiveExamRound: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundReasonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    cancelExamRound: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundReasonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    closeExamRound: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CloseRoundRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    setExamRoundGuestAlias: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                guestId: string;
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundAliasRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeExamRoundGuestDetails: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                guestId: string;
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getExamRoundLink: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundLinkView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    switchExamRoundLink: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundLinkRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundLinkView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    replaceExamRoundLink: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundLinkView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    openExamRound: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listExamRoundParticipants: {
        parameters: {
            query?: {
                after?: string;
                classId?: string;
                entry?: "AUDIENCE" | "LINK";
                first?: number;
                paperStatus?: ("TO_MARK" | "READY" | "RELEASED" | "CHANGED")[];
                q?: string;
                status?: "NOT_STARTED" | "IN_PROGRESS" | "HANDED_IN" | "ABSENT" | "RESTRICTED";
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    setExamRoundAlias: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                studentId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundAliasRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    countExamRoundParticipants: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantCountsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    invalidateExamRoundParticipants: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundRestrictionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    restoreExamRoundParticipants: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundRestrictionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    restrictExamRoundParticipants: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundRestrictionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    releaseExamRoundResults: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReleaseRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoundParticipantsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    sendExamRoundReminder: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoundReminderRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CreatedRoundReminderView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    sendFeedback: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SendFeedbackRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["FeedbackReceiptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listGradebook: {
        parameters: {
            query?: {
                after?: string;
                classId?: string;
                first?: number;
                handedInFrom?: string;
                handedInTo?: string;
                maxScore?: number;
                minScore?: number;
                q?: string;
                roundId?: string;
                status?: "HANDED_IN" | "LATE" | "NOT_HANDED_IN" | "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GradebookPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    exportGradebook: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GradebookExportRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GradebookExportView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getGradebookFigures: {
        parameters: {
            query?: {
                classId?: string;
                handedInFrom?: string;
                handedInTo?: string;
                maxScore?: number;
                minScore?: number;
                q?: string;
                roundId?: string;
                status?: "HANDED_IN" | "LATE" | "NOT_HANDED_IN" | "TO_MARK" | "READY" | "RELEASED" | "CHANGED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GradebookFiguresView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getGuestExamLink: {
        parameters: {
            query?: never;
            header?: {
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ExamLinkView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    startGuestAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getGuestAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                attemptId: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveGuestAnswers: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                attemptId: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AnswerRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AnswerResultsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    handInGuestAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                attemptId: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["AnswerRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptReceiptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordGuestLeaves: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                attemptId: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LeaveRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LeaveStateView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getGuestPicture: {
        parameters: {
            query?: never;
            header?: {
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                attemptId: string;
                code: string;
                mediaId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PictureLinkView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getGuestAttemptResult: {
        parameters: {
            query?: never;
            header?: {
                "X-Trellis-Guest-Key"?: string;
            };
            path: {
                attemptId: string;
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptResultView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createGuest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CreateGuestRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuestKeyView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getLearnerHome: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LearnerHomeView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getTeacherHome: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TeacherHomeView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getCourse_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LearnerCourseResponse"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listLiveChallenges: {
        parameters: {
            query?: {
                after?: string;
                classId?: string;
                first?: number;
                state?: "OPEN" | "FINISHED" | "CANCELLED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LiveChallengePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createLiveChallenge: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CreateLiveChallengeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CreatedLiveChallengeView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getLiveChallenge: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LiveChallengeView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    issueLiveChallengeTicket: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LiveTicketView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyAssignments: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                group?: "TO_DO" | "AGAIN" | "UPCOMING" | "DONE";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AssignmentPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyExamAssignment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                roundId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ExamAssignmentDetail"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    startMyAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
                "Trellis-Device"?: string;
            };
            path: {
                roundId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    countMyAssignments: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AssignmentCounts"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
            };
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveMyAnswers: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
            };
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AnswerRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AnswerResultsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    handInMyAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
            };
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "application/json": components["schemas"]["AnswerRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptReceiptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordMyLeaves: {
        parameters: {
            query?: never;
            header?: {
                "Trellis-Device"?: string;
            };
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LeaveRequest"][];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LeaveStateView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyAttemptResult: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptResultView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyCapabilities: {
        parameters: {
            query: {
                scope: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyCapabilitiesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyClassPost: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyClassPostView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyClasses: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyClassListItemView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyClass: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyClassView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyClassmates: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                q?: string;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyClassmatePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyClassPosts: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyClassPostPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyExamLink: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ExamLinkView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    startMyLinkAttempt: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
                "Trellis-Device"?: string;
            };
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AttemptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyGuides: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuidePreferencesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    setMyGuide: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                key: string;
                role: "TEACHER" | "STUDENT";
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SetGuidePreferenceRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuidePreferenceView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    importMyHiddenGuides: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ImportHiddenGuidesRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["GuidePreferencesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyLiveChallenges: {
        parameters: {
            query?: {
                after?: string;
                classId?: string;
                first?: number;
                state?: "OPEN" | "FINISHED" | "CANCELLED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyLiveChallengePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyLiveChallenge: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyLiveChallengeView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMistakes: {
        parameters: {
            query?: {
                origin?: string;
                page?: number;
                q?: string;
                size?: number;
                sort?: "RECENT" | "MOST_MISSED";
                source?: "EXAM" | "VIDEO" | "OWN_SET";
                state?: "OPEN" | "FIXED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MistakePageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    retryMistake: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RetryMistakeRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MistakeRetryView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMistakeOrigins: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
                source?: "EXAM" | "VIDEO" | "OWN_SET";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MistakeOriginPageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMistakePractice: {
        parameters: {
            query?: {
                entry?: string;
                origin?: string;
                source?: "EXAM" | "VIDEO" | "OWN_SET";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MistakeView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMistakeSummary: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MistakeSummaryView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listPracticeSets: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                q?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeSetPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createPracticeSet: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PracticeSetRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getPracticeSet: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updatePracticeSet: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PracticeSetRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    deletePracticeSet: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMockExams: {
        parameters: {
            query?: {
                page?: number;
                size?: number;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MockExamPageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    startMockExam: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["StartMockExamRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MockExamView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMockExam: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                examId: string;
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MockExamView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveMockAnswers: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                examId: string;
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MockAnswersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MockExamView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    submitMockExam: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                examId: string;
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MockAnswersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MockExamView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getPracticeProgress: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeProgressView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    checkPracticeAnswer: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                questionId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PracticeCheckRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeCheckView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordPracticeRun: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PracticeRunRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeRunView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getPracticeSummary: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeSummaryView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    readQuestionSet: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetReadView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listMyResults: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyResultPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    countMyResults: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyResultCountsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewGames: {
        parameters: {
            query?: {
                page?: number;
                q?: string;
                size?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewGamePageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getReviewGame: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                roundId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewGameDeckView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    checkReviewGameAnswer: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                questionId: string;
                roundId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReviewGameCheckRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeCheckView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveReviewGameRun: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                roundId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveReviewGameRunRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewGameRunView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listSharedQuestionSets: {
        parameters: {
            query?: {
                page?: number;
                q?: string;
                size?: number;
                subject?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SharedQuestionSetPageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyTeaching: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyTeachingView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    startTeaching: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyTeachingView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMyVideoAssignment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyVideoAssignmentView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    answerLessonSentence: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                cueIndex: number;
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AnswerLessonSentenceRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LessonAnswerView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    watchLessonSentence: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                cueIndex: number;
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyLessonProgressView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveLessonWord: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                wordId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyLessonProgressView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeLessonWord: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                wordId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MyLessonProgressView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMediaUrl: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MediaUrlView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    requestMediaUpload: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MediaUploadRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MediaUploadView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    completeMediaUpload: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MediaView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listInboxItems: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                kind?: "STUDENT_JOINED" | "ROUND_OPENED" | "REMINDER" | "RESULT_RELEASED" | "HAND_IN" | "CLASS_POST" | "LIVE_CHALLENGE_OPEN" | "DUE_DATE_CHANGED" | "ASSIGNMENT_CANCELLED";
                unread?: boolean;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["InboxPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    markInboxItemRead: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                itemId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    markInboxReadUntil: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReadUntilRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    streamInbox: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "text/event-stream": string;
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getUnreadCount: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["UnreadCountView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listNotifications: {
        parameters: {
            query?: {
                after?: string;
                audience?: "ALL" | "STAFF";
                createdFrom?: string;
                createdTo?: string;
                first?: number;
                publishedFrom?: string;
                publishedTo?: string;
                query?: string;
                severity?: "INFO" | "WARNING" | "CRITICAL";
                status?: "DRAFT" | "PUBLISHED" | "ARCHIVED";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createNotification: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NotificationContentRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getNotification: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateNotification: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["NotificationContentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    archiveNotification: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    publishNotification: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getNotificationStats: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                code: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["NotificationStatsResponse"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    replay: {
        parameters: {
            query?: {
                max?: number;
            };
            header?: never;
            path: {
                eventType: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReplayResponse"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    readModels: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": string[];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    rebuild: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                name: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RebuildResponse"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listPermissions: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PermissionView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    search: {
        parameters: {
            query?: {
                action?: string;
                actorId?: string;
                after?: string;
                aggregateId?: string;
                aggregateType?: string;
                correlationId?: string;
                first?: number;
                occurredFrom?: string;
                occurredTo?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuditEventPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    export: {
        parameters: {
            query?: {
                action?: string;
                actorId?: string;
                aggregateId?: string;
                aggregateType?: string;
                correlationId?: string;
                occurredFrom?: string;
                occurredTo?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "text/csv": string;
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getAuditSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AuditSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMaintenance: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MaintenanceView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateMaintenance: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateMaintenanceRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["MaintenanceView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    list: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                role?: string;
                scopeId?: string;
                scopeType?: string;
                subjectId?: string;
                subjectType?: "USER" | "SERVICE";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleGrantPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    grant: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RoleGrantRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["RoleGrantView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    revoke: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    searchSecurityEvents: {
        parameters: {
            query?: {
                action?: "LOGIN" | "REGISTER" | "VERIFY_EMAIL" | "REFRESH" | "LOGOUT" | "FORGOT_PASSWORD" | "RESET_PASSWORD" | "ROLE_GRANT" | "ROLE_REVOKE" | "ROLE_GRANT_LIST" | "COURSE_ACCESS" | "NOTIFICATION_ACCESS" | "QUESTION_SET_ACCESS" | "CLASS_ACCESS" | "VIDEO_TRANSCRIPT_ACCESS" | "AUTHENTICATE" | "REFRESH_REPLAY" | "PREVIEW_START" | "USER_ADMIN" | "AUDIT_ACCESS" | "DATA_EXPORT" | "PLATFORM_ADMIN" | "CAPTION_SOURCE_ACCESS" | "TRANSLATION_PROVIDER_ACCESS" | "VIDEO_MODERATION" | "WORKER_ACCESS";
                actorId?: string;
                after?: string;
                correlationId?: string;
                errorCode?: string;
                first?: number;
                occurredFrom?: string;
                occurredTo?: string;
                outcome?: "SUCCESS" | "REJECTED" | "ERROR";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SecurityEventPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getSeo: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SeoView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getSeoSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SeoSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateSeoSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateSeoSettingsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["SeoSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    start: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["StartPreviewRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PreviewResponse"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    get_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PreviewResponse"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    end: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listQuestionBanks: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionBankView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createQuestionBank: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionBankRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionBankView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    renameQuestionBank: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionBankRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionBankView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    archiveQuestionBank: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionBankView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listQuestionSets: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createQuestionSet: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionSetRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getQuestionSet: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveQuestionSet: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionSetRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    copyQuestions: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionCopyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listQuestionSetRevisions: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetRevisionListItemView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getQuestionSetRevision: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                number: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listQuestionSetShares: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetShareView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    shareQuestionSet: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionSetShareRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionSetShareView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    revokeQuestionSetShare: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                shareId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listQuestions: {
        parameters: {
            query?: {
                after?: string;
                bankId?: string;
                difficulty?: "EASY" | "MEDIUM" | "HARD";
                first?: number;
                q?: string;
                subject?: string;
                topic?: string;
                type?: "SINGLE_CHOICE" | "MULTIPLE_CHOICE" | "TRUE_FALSE" | "TRUE_FALSE_GROUP" | "SHORT_ANSWER" | "PAIR" | "ORDERING" | "ESSAY";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createQuestion: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getQuestion: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateQuestion: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuestionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listQuestionRevisions: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["QuestionRevisionListItemView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    answerReviewCard: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AnswerReviewCardRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewAnswerView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    undoReviewAnswer: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                clientReviewId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewCards: {
        parameters: {
            query?: {
                after?: string;
                cardType?: "WORD" | "SENTENCE";
                deck?: string;
                first?: number;
                forgetful?: boolean;
                language?: string;
                q?: string;
                sort?: "DUE" | "ADDED" | "LAPSES" | "NAME";
                state?: "NEW" | "LEARNING" | "REVIEW" | "RELEARNING" | "SUSPENDED";
                topic?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeWordSource: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                cardId: string;
                sourceId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getReviewCard: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateReviewCard: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateReviewCardRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    checkReviewCardAnswer: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CheckReviewCardAnswerRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TypedAnswerCheckView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordWordTopic: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordWordTopicRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["WordTopicResultView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    applyCardAction: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ApplyCardActionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CardsChangedView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    setCardTopic: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SetCardTopicRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CardsChangedView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reviewCardTotals: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardTotalsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewDays: {
        parameters: {
            query: {
                month: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewDayView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewDayAnswers: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                date: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewDayAnswerPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewDayDueCards: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                date: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewDecks: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["DeckView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reviewForecast: {
        parameters: {
            query?: {
                days?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ForecastDayView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getReviewProgress: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewProgressView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reviewQueue: {
        parameters: {
            query?: {
                deck?: string;
                extraNew?: boolean;
                language?: string;
                topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewQueueView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveSentence: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveSentenceRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeSentence: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                cardId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getReviewSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateReviewSettings: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateReviewSettingsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewSettingsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listReviewTopics: {
        parameters: {
            query?: {
                language?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TopicsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    savedInVideo: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoSavedView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveWord: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveWordRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ReviewCardView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getTranslationProviders: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationProvidersView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveTranslationProviders: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveTranslationProvidersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationProvidersView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveTranslationKey: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveTranslationKeyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationProvidersView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeTranslationKey: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationProvidersView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    previewTranslation: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PreviewTranslationRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationPreviewView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    testTranslationProvider: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: "GEMINI" | "ANTHROPIC" | "OPENAI" | "GOOGLE_TRANSLATE";
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["TestTranslationProviderRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationProviderTestView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reportTranslationKeyAnswered: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReportTranslationKeyAnsweredRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listTranslationProviderChanges: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationProviderChangePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    releaseTranslationCharacters: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReleaseTranslationCharactersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationBookingClosedView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reserveTranslationCharacters: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReserveTranslationCharactersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationReservationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    settleTranslationCharacters: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SettleTranslationCharactersRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationBookingClosedView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reportTranslationKeyLimited: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReportTranslationKeyLimitedRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reportTranslationKeyRefused: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReportTranslationKeyRefusedRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reportTranslationTokens: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReportTranslationTokensRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    readTranslationProviderKeys: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["WorkerTranslationProviderView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listClassVideoAssignments: {
        parameters: {
            query: {
                after?: string;
                classId: string;
                first?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoAssignmentPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getVideoAssignment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoAssignmentDetailView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    cancelVideoAssignment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoAssignmentView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    changeVideoAssignmentDueDate: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ChangeVideoAssignmentDueRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoAssignmentView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    remindVideoAssignment: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RemindVideoAssignmentRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CreatedAssignmentReminderView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listAssignmentStudents: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                q?: string;
                status?: "OVERDUE" | "NOT_STARTED" | "STARTED" | "QUIZ_MISSED" | "COMPLETED_LATE" | "COMPLETED";
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AssignmentStudentPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getAssignmentStudent: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                studentId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["AssignmentStudentView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getClassCardFigures: {
        parameters: {
            query: {
                classId: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["ClassCardFiguresView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getCaptionSources: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionSourcesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveCaptionPolicy: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveCaptionPolicyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionSourcesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reserveCaptionCall: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                source: "YOUTUBE" | "DAMI" | "SUPADATA" | "STREAMERS" | "DEAPI" | "AVAILABILITY";
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReserveCaptionCallRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionReservationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listCaptionChanges: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionChangePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getCaptionPolicy: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionPolicyView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    readProviderKeys: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["WorkerProviderKeyView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveProviderKey: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: "APIFY" | "SUPADATA";
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveProviderKeyRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionSourcesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeProviderKey: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: "APIFY" | "SUPADATA";
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionSourcesView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    settleCaptionCall: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                key: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SettleCaptionCallRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    reportCaptionStatus: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReportCaptionStatusRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getCaptionUsage: {
        parameters: {
            query?: {
                days?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["CaptionProviderUsageView"][];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listVideoLessons: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                language?: string;
                q?: string;
                sort?: "UPDATED" | "DUE" | "TITLE";
                status?: "DRAFT" | "UNASSIGNED" | "ACTIVE" | "ENDED" | "OVERDUE";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLessonPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    createVideoLesson: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LessonContentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLessonView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getVideoLesson: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLessonView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listLessonAssignments: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoAssignmentPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    assignVideoLesson: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AssignVideoLessonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoAssignmentView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveVideoLessonDraft: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LessonContentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LessonDraftView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    discardVideoLessonDraft: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordVideoLessonEmbedding: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LessonEmbeddingRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveVideoLesson: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LessonContentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLessonView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getVideoLessonTotals: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLessonTotalsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordAnswer: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordPracticeAnswerRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeAnswerView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getMe: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLearnerView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    importLibrary: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ImportVideoLibraryRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LibraryImportView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateNote: {
        parameters: {
            query?: never;
            header: {
                "If-Match": string;
            };
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["VideoNoteRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoNoteView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    deleteNote: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listHistory: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
                kind?: "FILL_BLANK" | "DICTATION" | "SHADOWING" | "LISTEN_REPEAT";
                videoId?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PracticeHistoryPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    updateSettings: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateVideoLearnerSettingsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoLearnerView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listVideos: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LibraryVideoPage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getVideo: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LibraryVideoView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    openVideo: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["OpenLibraryVideoRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LibraryVideoView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    removeVideo: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listNotes: {
        parameters: {
            query?: {
                after?: string;
                first?: number;
            };
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoNotePage"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    addNote: {
        parameters: {
            query?: never;
            header?: {
                "Idempotency-Key"?: string;
            };
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["VideoNoteRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoNoteView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordPosition: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordVideoPositionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listLatest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["LatestPracticeView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    requestTranscript: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RequestTranscriptRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranscriptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getTranscript: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranscriptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getReadings: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranscriptReadingView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    requestReadings: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranscriptReadingView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordReadingResult: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordReadingResultRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranscriptReadingView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordResult: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordTranscriptResultRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranscriptView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    requestTranslation: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RequestTranslationRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationRequestView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getTranslationRequest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                language: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationRequestView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordTranslationResult: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                language: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordTranslationResultRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationRequestView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    getTranslation: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                language: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    saveTranslation: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
                language: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveTranslationRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["TranslationView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    lookUp: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LookUpWordMeaningRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["WordMeaningView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listPublicVideos: {
        parameters: {
            query?: {
                captionKind?: "MANUAL" | "GENERATED";
                kind?: "TALK" | "INTERVIEW" | "NEWS" | "VLOG" | "LESSON" | "STORY" | "SONG";
                language?: string;
                length?: "SHORT" | "MEDIUM" | "LONG";
                level?: "A1" | "A2" | "B1" | "B2" | "C1" | "C2";
                page?: number;
                q?: string;
                size?: number;
                sort?: "POPULAR" | "NEWEST" | "SHORTEST";
                topic?: "FEELINGS" | "CHARACTER" | "PEOPLE" | "HOME" | "FOOD" | "CLOTHES" | "HEALTH" | "SCHOOL" | "WORK" | "MONEY" | "TRAVEL" | "NATURE" | "ANIMALS" | "ARTS" | "SPORTS" | "TECHNOLOGY" | "LAW" | "CULTURE" | "OTHER";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PublicVideoPageView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordVideoAvailability: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AvailabilityRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    deferVideoAvailability: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordVideoGroups: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordVideoGroupsRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["VideoGroupsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    recordVideoSortFailure: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                videoId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RecordSortFailureRequest"];
            };
        };
        responses: {
            /** @description No Content */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
    listPublicVideoSections: {
        parameters: {
            query?: {
                size?: number;
                sort?: "POPULAR" | "NEWEST" | "SHORTEST";
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "*/*": components["schemas"]["PublicVideoSectionsView"];
                };
            };
            /** @description Error (RFC 7807 problem details) */
            default: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["Problem"];
                };
            };
        };
    };
}
//# sourceMappingURL=openapi.d.ts.map