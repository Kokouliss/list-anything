package com.kokouliss.listanything.core.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import com.kokouliss.listanything.core.domain.model.InviteCode
import com.kokouliss.listanything.core.domain.model.JoinResult
import com.kokouliss.listanything.core.domain.model.Space
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** A new space called [name] that [user] owns alone, with the code that invites others to it. */
internal suspend fun FirebaseFirestore.newSpace(user: FirebaseUser, name: String): DocumentReference {
    val space = collection(Collections.SPACES).document()
    val code = InviteCode.generate()
    batch()
        .set(
            space,
            mapOf(
                Fields.NAME to name,
                Fields.OWNER_ID to user.uid,
                Fields.MEMBER_IDS to listOf(user.uid),
                Fields.MEMBERS to mapOf(user.uid to memberEntry(user)),
                Fields.INVITE_CODE to code,
                Fields.INVITED_EMAILS to emptyList<String>(),
                Fields.CREATED_AT to FieldValue.serverTimestamp(),
            ),
        )
        .set(collection(Collections.INVITES).document(code), mapOf(Fields.SPACE_ID to space.id))
        .commit()
        .logFailure("create space")
    return space
}

internal class FirestoreSpaceRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : SpaceRepository {

    private val spaces get() = db.collection(Collections.SPACES)
    private val invites get() = db.collection(Collections.INVITES)

    override fun observeSpaces(): Flow<List<Space>> = auth.userFlow().flatMapLatest { user ->
        if (user == null) {
            flowOf(emptyList())
        } else {
            spaces.whereArrayContains(Fields.MEMBER_IDS, user.uid).snapshots().map { snapshot ->
                snapshot.documents.mapNotNull { it.toSpace() }.sortedBy { it.name.lowercase() }
            }
        }
    }

    override fun observeInvitations(): Flow<List<Space>> = auth.userFlow().flatMapLatest { user ->
        val email = user?.verifiedEmail
        if (email == null) {
            flowOf(emptyList())
        } else {
            spaces.whereArrayContains(Fields.INVITED_EMAILS, email).snapshots().map { snapshot ->
                snapshot.documents.mapNotNull { it.toSpace() }
            }
        }
    }

    override fun observeSpace(spaceId: String): Flow<Space?> =
        spaces.document(spaceId).snapshots()
            .map { it.toSpace()?.takeIf { space -> space.members.any { m -> m.id == auth.currentUser?.uid } } }
            // Being removed from a space ends the listener with "permission denied".
            .catch { e -> if (e is FirebaseFirestoreException) emit(null) else throw e }

    override suspend fun createSpace(name: String) {
        db.newSpace(auth.requireUser(), name)
    }

    override suspend fun renameSpace(spaceId: String, name: String) {
        spaces.document(spaceId).update(Fields.NAME, name).logFailure("rename space")
    }

    override suspend fun joinWithCode(code: String): JoinResult {
        val user = auth.requireUser()
        val normalized = InviteCode.normalize(code)
        if (!InviteCode.isValid(normalized)) return JoinResult.InvalidCode

        return withTimeoutOrNull(JOIN_TIMEOUT_MS) {
            try {
                // Filtered on the device: a second server-side filter would need a composite index.
                val mine = spaces.whereArrayContains(Fields.MEMBER_IDS, user.uid).get().await()
                if (mine.documents.any { it.getString(Fields.INVITE_CODE) == normalized }) {
                    return@withTimeoutOrNull JoinResult.AlreadyMember
                }
                val spaceId = invites.document(normalized).get().await().getString(Fields.SPACE_ID)
                    ?: return@withTimeoutOrNull JoinResult.InvalidCode
                // The rules only accept a new member entry that carries the space's current invite code.
                spaces.document(spaceId).update(
                    FieldPath.of(Fields.MEMBER_IDS), FieldValue.arrayUnion(user.uid),
                    FieldPath.of(Fields.MEMBERS, user.uid),
                    db.memberEntry(user) + (Fields.INVITE_CODE to normalized),
                ).await()
                JoinResult.Joined
            } catch (e: FirebaseFirestoreException) {
                when (e.code) {
                    // The code was reset or the space was deleted after the invite was looked up.
                    Code.PERMISSION_DENIED, Code.NOT_FOUND -> JoinResult.InvalidCode
                    else -> JoinResult.Unavailable
                }
            }
        } ?: JoinResult.Unavailable
    }

    override suspend fun acceptInvitation(spaceId: String) {
        val user = auth.requireUser()
        // Invitations are only listed for a verified email, so there is nothing to accept without one.
        val email = user.verifiedEmail ?: return
        spaces.document(spaceId).update(
            FieldPath.of(Fields.MEMBER_IDS), FieldValue.arrayUnion(user.uid),
            FieldPath.of(Fields.MEMBERS, user.uid), db.memberEntry(user),
            FieldPath.of(Fields.INVITED_EMAILS), FieldValue.arrayRemove(email),
        ).logFailure("accept invitation")
    }

    override suspend fun declineInvitation(spaceId: String) {
        val email = auth.requireUser().verifiedEmail ?: return
        spaces.document(spaceId)
            .update(Fields.INVITED_EMAILS, FieldValue.arrayRemove(email))
            .logFailure("decline invitation")
    }

    override suspend fun inviteEmail(spaceId: String, email: String) {
        spaces.document(spaceId)
            .update(Fields.INVITED_EMAILS, FieldValue.arrayUnion(email))
            .logFailure("invite email")
    }

    override suspend fun cancelEmailInvite(spaceId: String, email: String) {
        spaces.document(spaceId)
            .update(Fields.INVITED_EMAILS, FieldValue.arrayRemove(email))
            .logFailure("cancel email invite")
    }

    override suspend fun removeMember(space: Space, memberId: String) {
        val newCode = InviteCode.generate()
        db.batch()
            .update(
                spaces.document(space.id),
                FieldPath.of(Fields.MEMBER_IDS), FieldValue.arrayRemove(memberId),
                FieldPath.of(Fields.MEMBERS, memberId), FieldValue.delete(),
                FieldPath.of(Fields.INVITE_CODE), newCode,
            )
            .replaceInvite(space, newCode)
            .commit()
            .logFailure("remove member")
    }

    override suspend fun resetInviteCode(space: Space) {
        val newCode = InviteCode.generate()
        db.batch()
            .update(spaces.document(space.id), Fields.INVITE_CODE, newCode)
            .replaceInvite(space, newCode)
            .commit()
            .logFailure("reset invite code")
    }

    override suspend fun leaveSpace(spaceId: String) {
        val user = auth.requireUser()
        spaces.document(spaceId).update(
            FieldPath.of(Fields.MEMBER_IDS), FieldValue.arrayRemove(user.uid),
            FieldPath.of(Fields.MEMBERS, user.uid), FieldValue.delete(),
        ).logFailure("leave space")
    }

    override suspend fun deleteSpace(space: Space) {
        // Only the space and its invite are deleted here. Everything under the space (lists, items,
        // photos, voice notes, drawings, suggestions) is deleted by cleanUpSpace in firebase/functions,
        // which also covers a phone that goes offline halfway.
        db.batch()
            .delete(invites.document(space.inviteCode))
            .delete(spaces.document(space.id))
            .commit()
            .logFailure("delete space")
    }

    /** The spaces the signed-in user is in, read once from the server. */
    internal suspend fun loadMySpaces(): List<Space> =
        spaces.whereArrayContains(Fields.MEMBER_IDS, auth.requireUser().uid).get().await().documents.mapNotNull { it.toSpace() }

    /** Shows [name] for the signed-in user in the member list of each of their spaces. */
    internal fun renameMe(name: String) = changeMe(Fields.NAME, name)

    /** Shows [photo], or with null the first letter again, for the signed-in user in each of their spaces. */
    internal fun showMyPhoto(photo: Blob?) = changeMe(Fields.PHOTO, photo ?: FieldValue.delete())

    private fun changeMe(field: String, value: Any) {
        val uid = auth.requireUser().uid
        spaces.whereArrayContains(Fields.MEMBER_IDS, uid).get()
            .addOnSuccessListener { mine ->
                mine.documents.forEach {
                    it.reference.update(FieldPath.of(Fields.MEMBERS, uid, field), value).logFailure("change the member's $field")
                }
            }
            .logFailure("find the spaces to change the member's $field in")
    }

    /**
     * Takes the signed-in user out of [space] for good, waiting for the server: a member leaves, the
     * owner hands the space to its next member, and the last person in it deletes it.
     */
    internal suspend fun leaveForGood(space: Space) {
        val uid = auth.requireUser().uid
        val next = space.members.firstOrNull { it.id != uid }
        when {
            next == null -> db.batch()
                .delete(invites.document(space.inviteCode))
                .delete(spaces.document(space.id))
                .commit().await()
            space.ownerId == uid -> spaces.document(space.id).update(
                FieldPath.of(Fields.OWNER_ID), next.id,
                FieldPath.of(Fields.MEMBER_IDS), FieldValue.arrayRemove(uid),
                FieldPath.of(Fields.MEMBERS, uid), FieldValue.delete(),
            ).await()
            else -> spaces.document(space.id).update(
                FieldPath.of(Fields.MEMBER_IDS), FieldValue.arrayRemove(uid),
                FieldPath.of(Fields.MEMBERS, uid), FieldValue.delete(),
            ).await()
        }
    }

    private fun WriteBatch.replaceInvite(space: Space, newCode: String): WriteBatch =
        delete(invites.document(space.inviteCode))
            .set(invites.document(newCode), mapOf(Fields.SPACE_ID to space.id))

    private companion object {
        const val JOIN_TIMEOUT_MS = 20_000L
    }
}
